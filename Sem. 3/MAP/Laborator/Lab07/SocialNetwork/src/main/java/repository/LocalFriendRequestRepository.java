package repository;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.Friendship;
import domain.FriendshipId;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static util.StreamHelper.stream;

/** Implements request operations over the configured in-memory or file storage. */
public final class LocalFriendRequestRepository implements FriendRequestRepository {
    private final Repository<Long, FriendRequest> requests;
    private final Repository<FriendshipId, Friendship> friendships;
    private long nextId;

    public LocalFriendRequestRepository(Repository<Long, FriendRequest> requests,
                                        Repository<FriendshipId, Friendship> friendships) {
        this.requests = requests;
        this.friendships = friendships;
        nextId = stream(requests.findAll()).mapToLong(FriendRequest::getId).max().orElse(0) + 1;
    }

    /** Validates the ID of a request whose other fields were checked by its constructor. */
    public static void validateStoredRequest(FriendRequest request) {
        if (request.getId() <= 0) {
            throw new IllegalArgumentException("Stored friend request IDs must be positive.");
        }
    }

    @Override
    public Optional<FriendRequest> findOne(Long id) {
        return requests.findOne(id);
    }

    @Override
    public Iterable<FriendRequest> findAll() {
        return requests.findAll();
    }

    @Override
    public List<FriendRequest> findReceived(long userId) {
        return stream(findAll())
                .filter(request -> request.getTo() == userId)
                .sorted(Comparator.comparing(FriendRequest::getId).reversed())
                .toList();
    }

    @Override
    public boolean hasPendingBetween(long firstId, long secondId) {
        return stream(findAll()).anyMatch(request ->
                request.getStatus() == FriendRequestStatus.PENDING
                        && ((request.getFrom() == firstId && request.getTo() == secondId)
                        || (request.getFrom() == secondId && request.getTo() == firstId)));
    }

    /** Assigns an ID to a new request. An explicit ID is used when restoring a deleted request. */
    @Override
    public synchronized Optional<FriendRequest> save(FriendRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Friend request cannot be null.");
        }
        if (request.getId() != 0) {
            Optional<FriendRequest> result = requests.save(request);
            if (result.isEmpty()) {
                nextId = Math.max(nextId, request.getId() + 1);
            }
            return result;
        }

        FriendshipId pair = new FriendshipId(request.getFrom(), request.getTo());
        if (friendships.findOne(pair).isPresent()
                || hasPendingBetween(request.getFrom(), request.getTo())) {
            throw new RepositoryException(
                    "A friendship or pending request already exists between these users.");
        }

        FriendRequest stored = new FriendRequest(nextId, request.getFrom(), request.getTo(),
                request.getStatus(), request.getDate());
        Optional<FriendRequest> result = requests.save(stored);
        if (result.isEmpty()) {
            request.setId(nextId++);
        }
        return result;
    }

    @Override
    public synchronized Optional<FriendRequest> update(FriendRequest request) {
        return requests.update(request);
    }

    @Override
    public synchronized Optional<FriendRequest> delete(Long id) {
        return requests.delete(id);
    }

    @Override
    public synchronized boolean respond(long requestId, long recipientId, FriendRequestStatus status) {
        if (status != FriendRequestStatus.APPROVED && status != FriendRequestStatus.REJECTED) {
            throw new IllegalArgumentException("The response must be APPROVED or REJECTED.");
        }

        FriendRequest request = findOne(requestId).orElse(null);
        if (request == null || request.getTo() != recipientId
                || request.getStatus() != FriendRequestStatus.PENDING) {
            return false;
        }

        FriendRequest answered = new FriendRequest(requestId, request.getFrom(), request.getTo(),
                status, request.getDate());
        if (status == FriendRequestStatus.REJECTED) {
            return update(answered).isEmpty();
        }

        Friendship friendship = new Friendship(request.getFrom(), request.getTo(), LocalDateTime.now());
        boolean created = friendships.save(friendship).isEmpty();
        try {
            if (update(answered).isPresent()) {
                throw new RepositoryException("The friend request disappeared while recording the response.");
            }
        }
        catch (RepositoryException failure) {
            if (created) {
                try {
                    friendships.delete(friendship.getId());
                }
                catch (RepositoryException recoveryError) {
                    failure.addSuppressed(recoveryError);
                    throw new RepositoryException("Approval failed and the new friendship could not be removed.",
                            failure);
                }
            }
            throw failure;
        }
        return true;
    }
}
