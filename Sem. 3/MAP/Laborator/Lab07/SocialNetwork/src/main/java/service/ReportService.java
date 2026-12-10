package  service;

import domain.FriendRequestStatus;
import domain.Friendship;
import domain.FriendshipId;
import repository.FriendRequestRepository;
import repository.Repository;
import repository.RepositoryException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static util.StreamHelper.stream;

public final class ReportService {
    private final Repository<FriendshipId, Friendship> friendshipRepository;
    private final FriendRequestRepository friendRequestRepository;

    /**
     * Creates a report service.
     * @param friendshipRepository repository containing friendships
     * @param friendRequestRepository repository containing friend requests
     */
    public ReportService(Repository<FriendshipId, Friendship> friendshipRepository,
                         FriendRequestRepository friendRequestRepository) {
        this.friendshipRepository = friendshipRepository;
        this.friendRequestRepository = friendRequestRepository;
    }

    /** Identifies the kind of activity shown in the history. */
    public enum HistoryType {
        FRIENDSHIP_CREATED,
        REQUEST_SENT,
        REQUEST_RECEIVED
    }

    /**
     * Represents one row in the history report.
     * @param date time when the friendship was created or the request was sent
     * @param type kind of activity
     * @param otherUserId ID of the other participant
     * @param status current request status, or {@code null} for a friendship
     */
    public record HistoryEntry(LocalDateTime date, HistoryType type, long otherUserId, FriendRequestStatus status) {}

    /**
     * Returns the user's friendships and sent or received requests in chronological order.
     * @param userId ID of the authenticated user
     * @param from first included day
     * @param to last included day
     * @return the history entries, or an empty list if there was no activity
     * @throws IllegalArgumentException if either date is missing or the interval is reversed
     * @throws RepositoryException if the report data cannot be read
     */
    public List<HistoryEntry> getHistory(long userId, LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new IllegalArgumentException("Invalid date range.");
        }

        Stream<HistoryEntry> friendships = stream(friendshipRepository.findAll())
                .filter(friendship -> friendship.getFirstUserId() == userId
                        || friendship.getSecondUserId() == userId)
                .map(friendship -> new HistoryEntry(
                        friendship.getFriendsSince(),
                        HistoryType.FRIENDSHIP_CREATED,
                        friendship.getFirstUserId() == userId
                                ? friendship.getSecondUserId() : friendship.getFirstUserId(),
                        null));

        Stream<HistoryEntry> requests = stream(friendRequestRepository.findAll())
                .filter(request -> request.getFrom() == userId || request.getTo() == userId)
                .map(request -> new HistoryEntry(
                        request.getDate(),
                        request.getFrom() == userId
                                ? HistoryType.REQUEST_SENT : HistoryType.REQUEST_RECEIVED,
                        request.getFrom() == userId ? request.getTo() : request.getFrom(),
                        request.getStatus()));

        return Stream.concat(friendships, requests)
                .filter(entry -> {
                    LocalDate day = entry.date().toLocalDate();
                    return !day.isBefore(from) && !day.isAfter(to);
                })
                .sorted(Comparator.comparing(HistoryEntry::date))
                .collect(Collectors.toList());
    }
}
