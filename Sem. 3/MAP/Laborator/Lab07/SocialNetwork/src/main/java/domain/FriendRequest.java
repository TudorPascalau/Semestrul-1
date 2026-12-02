package domain;

import java.time.LocalDateTime;

/** A persistent invitation from one user to another. */
public final class FriendRequest extends Entity<Long> {
    private final long from;
    private final long to;
    private final FriendRequestStatus status;
    private final LocalDateTime date;

    /**
     * Creates a friend request. A new invitation may use zero until storage assigns its ID.
     * @param id request ID
     * @param from sender's user ID
     * @param to recipient's user ID
     * @param status current request status
     * @param date time when the invitation was sent
     */
    public FriendRequest(Long id, long from, long to, FriendRequestStatus status, LocalDateTime date) {
        super(id);
        if (from <= 0 || to <= 0 || from == to || status == null || date == null) {
            throw new IllegalArgumentException("Invalid friend request.");
        }

        this.from = from;
        this.to = to;
        this.status = status;
        this.date = date;
    }

    /** @return sender's user ID */
    public long getFrom() { return from; }

    /** @return recipient's user ID */
    public long getTo() { return to; }

    /** @return current request status */
    public FriendRequestStatus getStatus() { return status; }

    /** @return time when the request was sent */
    public LocalDateTime getDate() { return date; }
}

