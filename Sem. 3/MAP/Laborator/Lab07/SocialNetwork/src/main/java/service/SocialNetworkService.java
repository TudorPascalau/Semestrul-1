package service;

import domain.*;
import repository.FriendRequestRepository;
import repository.PagingRepository;
import repository.Repository;
import repository.RepositoryException;
import repository.db.FriendshipDbRepository;
import repository.db.UserDbRepository;
import util.observer.Observable;
import util.observer.Observer;
import util.paging.Page;
import util.paging.Pageable;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static util.StreamHelper.stream;

/**
 * Coordinates network operations independently of the persistence backend.
 * Notifies registered observers after successful changes to users, friendships and friend requests.
 */
public class SocialNetworkService implements Observable {
    private final Repository<Long, User> userRepository;
    private final Repository<FriendshipId, Friendship> friendshipRepository;
    private final CommunityAnalyzer communityAnalyzer;
    private long nextUserId;

    private final FriendRequestRepository friendRequestRepository;
    private final List<Observer> observers = new ArrayList<>();

    /**
     * Creates a social network service.
     * @param userRepository user storage
     * @param friendshipRepository friendship storage
     * @param communityAnalyzer graph analysis
     * @param friendRequestRepository friend request storage
     * @throws IllegalArgumentException if any dependency is null
     * @throws ServiceException if a loaded friendship references a missing user
     * @throws RepositoryException if storage cannot be accessed
     */
    public SocialNetworkService(Repository<Long, User> userRepository,
            Repository<FriendshipId, Friendship> friendshipRepository,
            CommunityAnalyzer communityAnalyzer,
            FriendRequestRepository friendRequestRepository) {
        if (userRepository == null || friendshipRepository == null || communityAnalyzer == null || friendRequestRepository == null) {
            throw new IllegalArgumentException("Service dependencies cannot be null");
        }

        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
        this.communityAnalyzer = communityAnalyzer;
        this.friendRequestRepository = friendRequestRepository;

        validateLoadedRelationships();

        nextUserId = stream(userRepository.findAll())
                .mapToLong(User::getId)
                .max()
                .orElse(0L) + 1;
    }

    /**
     * @return whether both configured repositories support pagination
     * */
    public boolean supportsPaging() {
        return userRepository instanceof UserDbRepository && friendshipRepository instanceof FriendshipDbRepository;
    }

    /**
     * Adds a valid new user.
     * @param firstName given name
     * @param lastName family name
     * @return added user
     * @throws validation.ValidationException if the user is invalid
     * @throws ServiceException if the generated ID already exists
     * @throws RepositoryException if persistence fails
     */
    public User addUser(String firstName, String lastName) {
        User user = new User(nextUserId, firstName, lastName);
        if (userRepository.save(user).isPresent()) {
            throw new ServiceException("User already exists with id " + nextUserId);
        }
        nextUserId++;

        notifyObservers();

        return user;
    }

    /**
     * Updates the names of an existing user.
     * @param id ID of the user to update
     * @param firstName new first name
     * @param lastName new last name
     * @throws IllegalArgumentException if the ID is null
     * @throws validation.ValidationException if the updated user is invalid
     * @throws ServiceException if the user does not exist
     * @throws RepositoryException if persistence fails
     */
    public void updateUser(Long id, String firstName, String lastName) {
        User updatedUser = new User(id, firstName, lastName);

        if (userRepository.update(updatedUser).isPresent()) {
            throw new ServiceException("User with id " + id + " not found");
        }

        notifyObservers();
    }

    /**
     * Removes the user, incident friendships and sent or received requests.
     * Rollback is attempted on persistence failure.
     * @param id user ID
     * @throws IllegalArgumentException if id is null
     * @throws ServiceException if the user does not exist
     * @throws RepositoryException if persistence or rollback fails
     */
    public void removeUser(Long id) {
        ensureUserExists(id);

        if (userRepository instanceof UserDbRepository) {
            userRepository.delete(id).orElseThrow(() ->
                    new ServiceException("User with id " + id + " not found"));
            notifyObservers();
            return;
        }

        List<Friendship> incidentFriendships = incidentFriendships(id).toList();

        List<FriendRequest> incidentRequests = stream(friendRequestRepository.findAll())
                .filter(request -> request.getFrom() == id || request.getTo() == id)
                .toList();
        List<Runnable> restoreActions = new ArrayList<>();

        try {
            for (FriendRequest request : incidentRequests) {
                friendRequestRepository.delete(request.getId()).ifPresent(removed ->
                        restoreActions.add(() -> friendRequestRepository.save(removed)));
            }
            for (Friendship friendship : incidentFriendships) {
                friendshipRepository.delete(friendship.getId()).ifPresent(removed ->
                        restoreActions.add(() -> friendshipRepository.save(removed)));
            }

            userRepository.delete(id).orElseThrow(() ->
                    new ServiceException("User with id " + id + " not found"));
        }
        catch (RepositoryException | ServiceException e) {
            for (Runnable restore : restoreActions.reversed()) {
                try {
                    restore.run();
                }
                catch (RepositoryException recoveryError) {
                    e.addSuppressed(recoveryError);
                }
            }

            if (e.getSuppressed().length > 0) {
                throw new RepositoryException("Removal failed and rollback was incomplete; inspect the stored data.", e);
            }

            throw e;
        }

        notifyObservers();
    }

    /**
     * Returns current users.
     * @return current users
     * @throws RepositoryException if storage fails
     */
    public Iterable<User> getUsers() { return userRepository.findAll(); }

    /**
     * @param pageable page request
     * @return the requested page of users and the total user count
     */
    public Page<User> getUsersOnPage(Pageable pageable) {
        if (userRepository instanceof PagingRepository<Long, User> pagingRepository) {
            return pagingRepository.findAllOnPage(pageable);
        }
        throw new ServiceException("User pagination requires DATABASE.");
    }


    /**
     * Finds users matching the supplied condition.
     * @param filter condition used to select users
     * @return matching users; empty if none match
     * @throws IllegalArgumentException if filter is null
     * @throws RepositoryException if persistence fails
     */
    public List<User> findUsers(Predicate<User> filter) {
        return userRepository.findAll(filter);
    }

    /**
     * Returns users sorted using the supplied comparator.
     *
     * @param comparator ordering applied to users
     * @return a sorted, unmodifiable list; empty if no users exist
     * @throws IllegalArgumentException if comparator is null
     * @throws RepositoryException if persistence fails
     */
    public List<User> getSortedUsers(Comparator<User> comparator) {
        if (comparator == null) {
            throw new IllegalArgumentException("Comparator cannot be null");
        }

        return stream(userRepository.findAll())
                .sorted(comparator)
                .toList();
    }


    private Stream<Friendship> incidentFriendships(Long userId) {
        return stream(friendshipRepository.findAll())
                .filter(friendship -> friendship.getFirstUserId().equals(userId)
                        || friendship.getSecondUserId().equals(userId));
    }

    private User findExistingUser(Long id) {
        return userRepository.findOne(id).orElseThrow(() ->
                new ServiceException("User with id " + id + " not found"));
    }

    private void ensureUserExists(Long id) {
        findExistingUser(id);
    }

    /**
     * Adds a friendship between existing users.
     * @param firstUserId first participant
     * @param secondUserId second participant
     * @throws IllegalArgumentException if either ID is null
     * @throws ServiceException if a user is absent or the friendship exists
     * @throws validation.ValidationException if the friendship is invalid
     * @throws RepositoryException if persistence fails
     */
    public void addFriendship(Long firstUserId, Long secondUserId) {
        Friendship friendship = new Friendship(firstUserId, secondUserId,
                LocalDateTime.now().withSecond(0).withNano(0));

        ensureUserExists(firstUserId);
        ensureUserExists(secondUserId);

        if (friendshipRepository.save(friendship).isPresent()) {
            throw new ServiceException("Friendship already exists: " + friendship.getId());
        }

        notifyObservers();
    }

    /**
     * Updates the start date of an existing friendship.
     * @param firstUserId ID of one participant
     * @param secondUserId ID of the other participant
     * @param friendsSince new start date and time
     * @throws IllegalArgumentException if either participant ID is null
     * @throws validation.ValidationException if the updated friendship is invalid
     * @throws ServiceException if the friendship does not exist
     * @throws RepositoryException if persistence fails
     */
    public void updateFriendship(Long firstUserId, Long secondUserId, LocalDateTime friendsSince) {
        Friendship updatedFriendship = new Friendship(firstUserId, secondUserId, friendsSince);

        if (friendshipRepository.update(updatedFriendship).isPresent()) {
            throw new ServiceException("Friendship does not exist: " + updatedFriendship.getId());
        }

        notifyObservers();
    }

    /**
     * Removes a friendship by its participant IDs.
     * @param firstUserId first participant
     * @param secondUserId second participant
     * @throws IllegalArgumentException if either ID is null
     * @throws ServiceException if the friendship does not exist
     * @throws RepositoryException if persistence fails
     */
    public void removeFriendship(Long firstUserId, Long secondUserId) {
        friendshipRepository.delete(new FriendshipId(firstUserId, secondUserId)).orElseThrow(() ->
                        new ServiceException("Friendship does not exist"));

        notifyObservers();
    }
    /**
     * Returns current friendships.
     * @return current friendships
     * @throws RepositoryException if storage fails
     */
    public Iterable<Friendship> getFriendships() { return friendshipRepository.findAll(); }

    /**
     * @param pageable page request
     * @return the requested page of friendships and the total friendship count
     */
    public Page<Friendship> getFriendshipsOnPage(Pageable pageable) {
        if (friendshipRepository instanceof PagingRepository<FriendshipId, Friendship> pagingRepository) {
            return pagingRepository.findAllOnPage(pageable);
        }
        throw new ServiceException("Friendship pagination requires DATABASE.");
    }

    /**
     * @param userId ID of the user whose friends are requested
     * @param pageable page request
     * @return the requested page of friends and the total friend count
     */
    public Page<User> getFriendsOnPage(Long userId, Pageable pageable) {
        if (friendshipRepository instanceof FriendshipDbRepository dbRepository) {
            ensureUserExists(userId);
            return dbRepository.findFriendsOnPage(userId, pageable);
        }
        throw new ServiceException("Friend pagination requires DATABASE.");
    }

    /**
     * @param userId ID of the user whose friends are requested
     * @return all friends ordered by user ID
     */
    public List<User> getFriends(Long userId) {
        ensureUserExists(userId);
        return incidentFriendships(userId)
                .map(friendship -> friendship.getFirstUserId().equals(userId)
                        ? friendship.getSecondUserId() : friendship.getFirstUserId())
                .map(this::findExistingUser)
                .sorted(Comparator.comparing(User::getId))
                .toList();
    }

    private void validateLoadedRelationships() {
        stream(friendshipRepository.findAll()).flatMap(friendship -> java.util.stream.Stream.of(
                        friendship.getFirstUserId(), friendship.getSecondUserId())).forEach(this::ensureUserExists);
        if (!(userRepository instanceof UserDbRepository)) {
            for (FriendRequest request : friendRequestRepository.findAll()) {
                ensureUserExists(request.getFrom());
                ensureUserExists(request.getTo());
            }
        }
    }

    private FriendshipGraph buildFriendshipGraph() {
        return new FriendshipGraph(userRepository.findAll(), friendshipRepository.findAll());
    }
    /**
     * Finds communities in the network.
     * @return connected components
     * @throws RepositoryException if storage fails
     */
    public List<Community> getCommunities() {
        return communityAnalyzer.findCommunities(buildFriendshipGraph());
    }
    /**
     * Counts communities.
     * @return number of connected components
     * @throws RepositoryException if storage fails
     */
    public int getCommunityCount() { return getCommunities().size(); }
    /**
     * Finds the most sociable community.
     * @return the component with the longest simple path
     * @throws ServiceException if the network is empty
     * @throws RepositoryException if storage fails
     */
    public Community getMostSociableCommunity() {
        return communityAnalyzer.findMostSociableCommunity(buildFriendshipGraph()).
                orElseThrow(() -> new ServiceException("No communities found in the network."));
    }

    /**
     * Registers a subscriber for future network changes.
     * @param observer subscriber to notify after a successful change
     */
    @Override
    public void addObserver(Observer observer) {
        observers.add(observer);
    }

    /**
     * Removes the first registration of the given subscriber, if present.
     * @param observer subscriber to unregister
     */
    @Override
    public void removeObserver(Observer observer) {
        observers.remove(observer);
    }

    /**
     * Calls {@link Observer#update()} synchronously on a snapshot of the subscriber list.
     * Registrations added or removed during notification take effect on subsequent calls.
     */
    @Override
    public void notifyObservers() {
        for (Observer observer : List.copyOf(observers)) {
            observer.update();
        }
    }

    /**
     * Lists the requests received by a user, including pending and answered requests.
     * @param userId recipient's user ID
     * @return the received requests in descending request ID order, or an empty list if there are none
     * @throws RepositoryException if the requests cannot be read from storage
     */
    public List<FriendRequest> getReceivedRequests(long userId) {
        return friendRequestRepository.findReceived(userId);
    }

    /**
     * Saves a new pending friend request and notifies observers after it is saved.
     * @param fromId sender's user ID
     * @param toId recipient's user ID
     * @throws ServiceException if either user is missing, the sender and recipient are the same,
     *         the users are already friends, or a pending request exists in either direction
     * @throws RepositoryException if storage access fails or a conflict prevents saving the request
     */
    public void sendFriendRequest(long fromId, long toId) {
        if (fromId == toId) {
            throw new ServiceException("You cannot send a friend request to yourself.");
        }

        ensureUserExists(fromId);
        ensureUserExists(toId);

        FriendshipId pair = new FriendshipId(fromId, toId);
        if (friendshipRepository.findOne(pair).isPresent()) {
            throw new ServiceException("These users are already friends.");
        }

        if (friendRequestRepository.hasPendingBetween(fromId, toId)) {
            throw new ServiceException("There is already a pending request between these users.");
        }

        FriendRequest request = new FriendRequest(0L, fromId, toId,
                FriendRequestStatus.PENDING, LocalDateTime.now());
        if (friendRequestRepository.save(request).isPresent()) {
            throw new RepositoryException("Could not save friend request.");
        }
        notifyObservers();
    }

    /**
     * Records the recipient's response to a pending friend request.
     * @param recipientId user ID of the recipient answering the request
     * @param requestId ID of the request to answer
     * @param response either APPROVED or REJECTED
     * @throws IllegalArgumentException if the response is neither approved nor rejected
     * @throws ServiceException if the request is missing, belongs to another recipient, or is no longer pending
     * @throws RepositoryException if the request cannot be read or the response cannot be saved
     */
    public void answerFriendRequest(long recipientId, long requestId, FriendRequestStatus response) {
        if (response != FriendRequestStatus.APPROVED && response != FriendRequestStatus.REJECTED) {
            throw new IllegalArgumentException("The response must be APPROVED or REJECTED.");
        }

        FriendRequest request = friendRequestRepository.findOne(requestId)
                .orElseThrow(() -> new ServiceException("Friend request not found."));

        if (request.getTo() != recipientId) {
            throw new ServiceException("Only the recipient can answer this request.");
        }
        if (request.getStatus() != FriendRequestStatus.PENDING
                || !friendRequestRepository.respond(requestId, recipientId, response)) {
            throw new ServiceException("This request is no longer pending.");
        }

        notifyObservers();
    }
}
