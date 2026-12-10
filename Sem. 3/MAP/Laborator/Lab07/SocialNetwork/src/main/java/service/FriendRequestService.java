package service;

import domain.*;
import repository.FriendRequestRepository;
import repository.Repository;
import repository.RepositoryException;
import util.observer.SocialNetworkObservable;

import java.time.LocalDateTime;
import java.util.List;

public class FriendRequestService extends SocialNetworkObservable {

    private final Repository<Long, User> userRepository;
    private final FriendRequestRepository friendRequestRepository;
    private final Repository<FriendshipId, Friendship> friendshipRepository;


    /**
     * Creates a service for sending, listing and answering friend requests.
     * @param userRepository repository used to check that the sender and recipient exist
     * @param friendRequestRepository repository used to store and respond to requests
     * @param friendshipRepository repository used to check for existing friendships
     * @throws IllegalArgumentException if any repository is null
     */
    public FriendRequestService(
            Repository<Long, User> userRepository,
            FriendRequestRepository friendRequestRepository,
            Repository<FriendshipId, Friendship> friendshipRepository) {

        if (userRepository == null || friendRequestRepository == null || friendshipRepository == null) {
            throw new IllegalArgumentException("Service dependencies cannot be null.");
        }

        this.userRepository = userRepository;
        this.friendRequestRepository = friendRequestRepository;
        this.friendshipRepository = friendshipRepository;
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

    private void ensureUserExists(long userId) {
        userRepository.findOne(userId).orElseThrow(() -> new ServiceException("User #" + userId + " does not exist."));
    }
}
