package  service;

import domain.*;
import repository.FriendRequestRepository;
import repository.Repository;
import repository.RepositoryException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static util.StreamHelper.stream;

public final class ReportService {
    private final Repository<FriendshipId, Friendship> friendshipRepository;
    private final FriendRequestRepository friendRequestRepository;
    private final Repository<Long, User> userRepository;
    /**
     * Creates a report service.
     * @param userRepository repository containing users
     * @param friendshipRepository repository containing friendships
     * @param friendRequestRepository repository containing friend requests
     */
    public ReportService(Repository<Long, User> userRepository, Repository<FriendshipId, Friendship> friendshipRepository,
                         FriendRequestRepository friendRequestRepository) {
        this.userRepository = userRepository;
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

    /**
     * Represents a user and their friend count in the ranking.
     * @param userId user ID
     * @param firstName given name
     * @param lastName family name
     * @param friendCount number of friends
     */
    public record UserStat(long userId, String firstName, String lastName, long friendCount) {}

    /**
     * Returns the users with the most friends.
     * @param limit maximum number of users to return
     * @return the ranking ordered by friend count descending, then by name and ID
     * @throws IllegalArgumentException if the limit is less than one
     * @throws RepositoryException if the users or friendships cannot be read
     */
    public List<UserStat> getTopUsers(int limit) {

        if(limit < 1) {
            throw new IllegalArgumentException("Limit must be greater than 0.");
        }

        List<User> users = stream(userRepository.findAll()).toList();
        FriendshipGraph graph = new FriendshipGraph(users, friendshipRepository.findAll());

        return users.stream().map(user -> new UserStat(
                    user.getId(),
                    user.getFirstName(),
                    user.getLastName(),
                    graph.getNeighbors(user.getId()).size()))
                .sorted(Comparator.comparingLong(UserStat::friendCount).reversed()
                    .thenComparing(UserStat::lastName, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(UserStat::firstName, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(UserStat::userId))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Represents a suggested friend and the number of mutual friends.
     * @param userId ID of the suggested user
     * @param firstName given name of the suggested user
     * @param lastName family name of the suggested user
     * @param mutualFriendCount number of friends shared with the current user
     */
    public record FriendSuggestion(
            long userId, String firstName, String lastName, long mutualFriendCount) {}

    /**
     * Finds friends of friends, ordered by mutual friend count descending.
     * Ties are ordered by last name, first name and user ID.
     * @param userId ID of the authenticated user
     * @return the suggestions, or an empty list if no candidates are found
     * @throws IllegalArgumentException if the user or a friendship participant is absent
     * @throws RepositoryException if the users or friendships cannot be read
     */
    public List<FriendSuggestion> getFriendSuggestions(long userId) {
        List<User> users = stream(userRepository.findAll()).toList();
        FriendshipGraph graph = new FriendshipGraph(users, friendshipRepository.findAll());
        Set<Long> friends = graph.getNeighbors(userId);

        Map<Long, Long> mutualCounts = friends.stream()
                .flatMap(friendId -> graph.getNeighbors(friendId).stream())
                .filter(candidateId -> candidateId != userId && !friends.contains(candidateId))
                .collect(Collectors.groupingBy(candidateId -> candidateId, Collectors.counting()));

        return users.stream()
                .filter(user -> mutualCounts.containsKey(user.getId()))
                .map(user -> new FriendSuggestion(
                        user.getId(),
                        user.getFirstName(),
                        user.getLastName(),
                        mutualCounts.get(user.getId())
                ))
                .sorted(Comparator.comparingLong(FriendSuggestion::mutualFriendCount).reversed()
                .thenComparing(FriendSuggestion::lastName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(FriendSuggestion::firstName, String.CASE_INSENSITIVE_ORDER)
                .thenComparingLong(FriendSuggestion::userId))
                .collect(Collectors.toList());
    }

    /**
     * Counts the current user's requests with a given status.
     * @param status current request status
     * @param count number of sent and received requests with that status
     */
    public record RequestStatusCount(FriendRequestStatus status, long count) {}

    /**
     * Counts the current user's friendships created in a given month.
     * @param month year and month when the friendships were created
     * @param count number of friendships created in that month
     */
    public record MonthlyFriendshipCount(YearMonth month, long count) {}

    /**
     * Contains the data displayed in the statistics report.
     * @param requestsByStatus counts for all request statuses
     * @param friendshipsByMonth counts for months with at least one new friendship
     */
    public record Statistics(
            List<RequestStatusCount> requestsByStatus,
            List<MonthlyFriendshipCount> friendshipsByMonth) {}

    /**
     * Calculates request and friendship statistics for the authenticated user.
     * @param userId ID of the authenticated user
     * @return request counts by status and chronological friendship counts by month
     * @throws RepositoryException if requests or friendships cannot be read
     */
    public Statistics getStatistics(long userId) {
        Map<FriendRequestStatus, Long> requestCounts = stream(friendRequestRepository.findAll())
                .filter(request -> request.getFrom() == userId || request.getTo() == userId)
                .collect(Collectors.groupingBy(FriendRequest::getStatus, Collectors.counting()));

        List<RequestStatusCount> requestByStatus = Arrays.stream(FriendRequestStatus.values())
                .map(status -> new RequestStatusCount(status, requestCounts.getOrDefault(status,0L)))
                .toList();

        Map<YearMonth, Long> friendShipCounts = stream(friendshipRepository.findAll())
                .filter(friendship -> friendship.getFirstUserId() == userId
                        || friendship.getSecondUserId() == userId)
                .collect(Collectors.groupingBy(friendship -> YearMonth.from(friendship.getFriendsSince()), Collectors.counting()));

        List<MonthlyFriendshipCount> friendshipsByMonth = friendShipCounts.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new MonthlyFriendshipCount(entry.getKey(), entry.getValue()))
                .toList();

        return new Statistics(requestByStatus, friendshipsByMonth);
    }
}
