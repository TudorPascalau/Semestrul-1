package repository;

import domain.FriendRequest;
import domain.FriendRequestStatus;

import java.util.List;

/** Storage and response operations shared by all friend request backends. */
public interface FriendRequestRepository extends Repository<Long, FriendRequest> {
    /** Returns the recipient's requests in descending ID order. */
    List<FriendRequest> findReceived(long userId);

    /** Checks whether either user has a pending request to the other. */
    boolean hasPendingBetween(long firstId, long secondId);

    /**
     * Answers a pending request and creates the friendship on approval.
     * @return whether the request was pending and belonged to the given recipient
     */
    boolean respond(long requestId, long recipientId, FriendRequestStatus status);
}
