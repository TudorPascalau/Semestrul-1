package service;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.Friendship;
import domain.FriendshipId;
import domain.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import repository.LocalFriendRequestRepository;
import repository.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.MockitoAnnotations.openMocks;

class FriendRequestServiceTest {
    @Mock private Repository<Long, User> users;
    @Mock private Repository<Long, FriendRequest> requests;
    @Mock private Repository<FriendshipId, Friendship> friendships;

    private AutoCloseable mocks;
    private FriendRequestService service;
    private FriendRequest pending;

    @BeforeEach
    void setUp() {
        mocks = openMocks(this);
        when(requests.findAll()).thenReturn(List.of());

        var requestRepository = new LocalFriendRequestRepository(requests, friendships);
        service = new FriendRequestService(users, requestRepository, friendships);
        pending = new FriendRequest(10L, 1L, 2L, FriendRequestStatus.PENDING,
                LocalDateTime.of(2026, 12, 1, 10, 0));
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void rejectsRequestToSelf() {
        assertThrows(ServiceException.class, () -> service.sendFriendRequest(1L, 1L));

        verify(requests, never()).save(any());
    }

    @Test
    void rejectsDuplicatePendingRequestInReverseDirection() {
        when(users.findOne(1L)).thenReturn(
                Optional.of(new User(1L, "Ana", "Pop", "ana", null)));
        when(users.findOne(2L)).thenReturn(
                Optional.of(new User(2L, "Vlad", "Ionescu", "vlad", null)));
        when(friendships.findOne(new FriendshipId(1L, 2L))).thenReturn(Optional.empty());
        when(requests.findAll()).thenReturn(List.of(pending));

        assertThrows(ServiceException.class, () -> service.sendFriendRequest(2L, 1L));

        verify(requests, never()).save(any());
    }

    @Test
    void approvalUpdatesStatusAndSavesFriendship() {
        when(requests.findOne(10L)).thenReturn(Optional.of(pending));
        when(requests.update(any())).thenReturn(Optional.empty());
        when(friendships.save(any())).thenReturn(Optional.empty());

        service.answerFriendRequest(2L, 10L, FriendRequestStatus.APPROVED);

        verify(requests).update(argThat(request ->
                request.getId() == 10L && request.getStatus() == FriendRequestStatus.APPROVED));
        verify(friendships).save(argThat(friendship ->
                friendship.getId().equals(new FriendshipId(1L, 2L))));
    }

    @Test
    void rejectionUpdatesStatusWithoutSavingFriendship() {
        when(requests.findOne(10L)).thenReturn(Optional.of(pending));
        when(requests.update(any())).thenReturn(Optional.empty());

        service.answerFriendRequest(2L, 10L, FriendRequestStatus.REJECTED);

        verify(requests).update(argThat(request ->
                request.getId() == 10L && request.getStatus() == FriendRequestStatus.REJECTED));
        verify(friendships, never()).save(any());
    }
}
