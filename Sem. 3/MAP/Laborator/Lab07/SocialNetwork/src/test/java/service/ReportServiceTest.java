package service;

import domain.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import repository.FriendRequestRepository;
import repository.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static domain.FriendRequestStatus.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.mockito.MockitoAnnotations.openMocks;
import static service.ReportService.*;

class ReportServiceTest {
    private static final LocalDateTime NOVEMBER = LocalDateTime.of(2026, 11, 16, 10, 0);
    private static final LocalDateTime DECEMBER = LocalDateTime.of(2026, 12, 16, 10, 0);

    @Mock private Repository<Long, User> users;
    @Mock private Repository<FriendshipId, Friendship> friendships;
    @Mock private FriendRequestRepository requests;

    private AutoCloseable mocks;
    private ReportService service;

    @BeforeEach
    void setUp() {
        mocks = openMocks(this);
        service = new ReportService(users, friendships, requests);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void historyFiltersByUserAndDateAndSortsChronologically() {
        when(friendships.findAll()).thenReturn(List.of(
                new Friendship(1L, 2L, DECEMBER.plusMinutes(5))));
        when(requests.findAll()).thenReturn(List.of(
                new FriendRequest(10L, 3L, 1L, PENDING, DECEMBER.plusMinutes(10)),
                new FriendRequest(11L, 1L, 2L, APPROVED, DECEMBER),
                new FriendRequest(12L, 1L, 3L, REJECTED, NOVEMBER),
                new FriendRequest(13L, 2L, 3L, PENDING, DECEMBER)));

        LocalDate day = DECEMBER.toLocalDate();
        assertEquals(List.of(
                new HistoryEntry(DECEMBER, HistoryType.REQUEST_SENT, 2L, APPROVED),
                new HistoryEntry(DECEMBER.plusMinutes(5), HistoryType.FRIENDSHIP_CREATED, 2L, null),
                new HistoryEntry(DECEMBER.plusMinutes(10), HistoryType.REQUEST_RECEIVED, 3L, PENDING)
        ), service.getHistory(1L, day, day));
    }

    @Test
    void historyRejectsReversedDates() {
        assertThrows(IllegalArgumentException.class, () ->
                service.getHistory(1L, DECEMBER.toLocalDate(), NOVEMBER.toLocalDate()));
    }

    @Test
    void topUsersSortsByFriendCountThenNameAndAppliesLimit() {
        when(users.findAll()).thenReturn(List.of(
                new User(1L, "Ana", "Pop", "ana", null),
                new User(2L, "Vlad", "Zamfir", "vlad", null),
                new User(3L, "Mara", "Ionescu", "mara", null)));
        when(friendships.findAll()).thenReturn(List.of(
                new Friendship(1L, 2L, DECEMBER),
                new Friendship(1L, 3L, DECEMBER)));

        assertEquals(List.of(
                new UserStat(1L, "Ana", "Pop", 2),
                new UserStat(3L, "Mara", "Ionescu", 1)
        ), service.getTopUsers(2));
    }

    @Test
    void suggestionsExcludeExistingFriendsAndSortByMutualFriends() {
        when(users.findAll()).thenReturn(List.of(
                new User(1L, "Ana", "Pop", "ana", null),
                new User(2L, "Vlad", "Zamfir", "vlad", null),
                new User(3L, "Mara", "Ionescu", "mara", null),
                new User(4L, "Dan", "Dinu", "dan", null),
                new User(5L, "Ioana", "Rusu", "ioana", null)));
        when(friendships.findAll()).thenReturn(List.of(
                new Friendship(1L, 2L, DECEMBER),
                new Friendship(1L, 3L, DECEMBER),
                new Friendship(2L, 3L, DECEMBER),
                new Friendship(2L, 4L, DECEMBER),
                new Friendship(3L, 4L, DECEMBER),
                new Friendship(2L, 5L, DECEMBER)));

        assertEquals(List.of(
                new FriendSuggestion(4L, "Dan", "Dinu", 2),
                new FriendSuggestion(5L, "Ioana", "Rusu", 1)
        ), service.getFriendSuggestions(1L));
    }

    @Test
    void statisticsCountRequestsByStatusAndFriendshipsByMonth() {
        when(requests.findAll()).thenReturn(List.of(
                new FriendRequest(10L, 1L, 2L, APPROVED, NOVEMBER),
                new FriendRequest(11L, 3L, 1L, APPROVED, DECEMBER),
                new FriendRequest(12L, 1L, 4L, PENDING, DECEMBER),
                new FriendRequest(13L, 2L, 3L, REJECTED, DECEMBER)));
        when(friendships.findAll()).thenReturn(List.of(
                new Friendship(1L, 3L, DECEMBER),
                new Friendship(2L, 4L, DECEMBER),
                new Friendship(1L, 2L, NOVEMBER)));

        Statistics result = service.getStatistics(1L);

        assertEquals(3, result.requestsByStatus().size());
        assertTrue(result.requestsByStatus().containsAll(List.of(
                new RequestStatusCount(APPROVED, 2),
                new RequestStatusCount(PENDING, 1),
                new RequestStatusCount(REJECTED, 0))));
        assertEquals(List.of(
                new MonthlyFriendshipCount(YearMonth.of(2026, 11), 1),
                new MonthlyFriendshipCount(YearMonth.of(2026, 12), 1)
        ), result.friendshipsByMonth());
    }
}
