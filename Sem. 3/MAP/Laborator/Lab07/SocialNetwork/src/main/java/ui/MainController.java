package ui;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.User;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import javafx.stage.Window;
import repository.RepositoryException;
import service.*;
import util.observer.Observer;
import util.paging.Page;
import util.paging.Pageable;
import validation.ValidationException;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Shows users, their friends and received friend requests and observes service changes. */
public final class MainController implements Observer {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.ENGLISH);

    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, Long> idColumn;
    @FXML private TableColumn<User, String> firstNameColumn;
    @FXML private TableColumn<User, String> lastNameColumn;
    @FXML private Label usersPageLabel;
    @FXML private Button previousUsers;
    @FXML private Button nextUsers;

    @FXML private Label currentUserLabel;
    @FXML private ListView<User> friendsList;
    @FXML private Label friendsPageLabel;
    @FXML private Button previousFriends;
    @FXML private Button nextFriends;
    @FXML private Button removeFriendButton;
    @FXML private ListView<FriendRequest> requestsList;
    @FXML private Button approveButton;
    @FXML private Button rejectButton;
    @FXML private TextField recipientId;

    private SocialNetworkService service;
    private FriendRequestService requestService;
    private AuthenticationService authenticationService;
    private ReportService reportService;

    private int pageSize;
    private int usersPage;
    private int friendsPage;

    private Long authenticatedUserId;


    /** Connects controls to their models and installs the selection listener. */
    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));

        requestsList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(FriendRequest request, boolean empty) {
                super.updateItem(request, empty);
                setText(empty ? null : formatRequest(request));
            }
        });

        var selectedUser = usersTable.getSelectionModel().selectedItemProperty();
        var noUserSelected = selectedUser.isNull();
        removeFriendButton.disableProperty().bind(
                friendsList.getSelectionModel().selectedItemProperty().isNull());

        setRequestButtons(null);

        var selectedRequest = requestsList.getSelectionModel().selectedItemProperty();

        selectedRequest.addListener(
                (observable, oldRequest, newRequest) -> {
            setRequestButtons(newRequest);
        });

    }

    /** Enables answers only for a pending request. */
    private void setRequestButtons(FriendRequest request) {
        boolean disabled = request == null || request.getStatus() != FriendRequestStatus.PENDING;
        approveButton.setDisable(disabled);
        rejectButton.setDisable(disabled);
    }


    private String formatRequest(FriendRequest request) {
        return "#%s · From #%s · %s · %s".formatted(
                request.getId(),
                request.getFrom(),
                request.getStatus(),
                request.getDate().format(DATE_FORMAT));
    }

    /**
     * Loads the initial account view and subscribes to network and friend request changes.
     * @param service service for users and friendships
     * @param requestService service for sending, receiving and answering friend requests
     * @param authenticationService service used to look up the authenticated account
     * @param reportService service used to generate reports for the authenticated account
     * @param pageSize maximum number of entries per page, or zero when paging is disabled
     * @param authenticatedUserId ID of the account that signed in
     * @throws RepositoryException if the initial account data cannot be read
     */
    public void setService(SocialNetworkService service,
                           FriendRequestService requestService,
                           AuthenticationService authenticationService,
                           ReportService reportService,
                           int pageSize,
                           Long authenticatedUserId) {
        this.service = service;
        this.requestService = requestService;
        this.authenticationService = authenticationService;
        this.reportService = reportService;
        this.pageSize = pageSize;
        this.authenticatedUserId = authenticatedUserId;

        loadUsers(usersPage);
        service.addObserver(this);
        requestService.addObserver(this);
    }

    /**
     * Reloads the current page and the authenticated account's details after a service notification.
     */
    @Override
    public void update() {
        runAction(() -> loadUsers(usersPage));
    }

    /** Loads users and restores the selected user if still visible.
     * @param pageNumber zero-based index of the requested users page
     * @throws IllegalArgumentException if the requested page index is negative
     * @throws RepositoryException if the users or their details cannot be read
     * @throws ServiceException if the service cannot provide paginated users
     *         or the selected user's details
     */
    private void loadUsers(int pageNumber) {
        List<User> users;
        if (service.supportsPaging()) {
            Page<User> page = service.getUsersOnPage(new Pageable(pageNumber, pageSize));
            int totalPages = pageCount(page.totalNumberOfElements());

            if (pageNumber >= totalPages) {
                pageNumber = totalPages - 1;
                page = service.getUsersOnPage(new Pageable(pageNumber, pageSize));
            }
            usersPage = pageNumber;
            users = page.elementsOnPage();
            usersPageLabel.setText("Page " + (usersPage + 1) + " of " + totalPages);
            previousUsers.setDisable(usersPage == 0);
            nextUsers.setDisable(usersPage + 1 >= totalPages);
        }
        else {
            usersPage = 0;
            users = service.getSortedUsers(Comparator.comparing(User::getId));
            usersPageLabel.setText("All users");
            previousUsers.setDisable(true);
            nextUsers.setDisable(true);
        }

        usersTable.getItems().setAll(users);
        User current = authenticationService.findUser(authenticatedUserId).orElse(null);

        if (current == null) {
            ((Stage) window()).close();
            return;
        }

        loadDetails(current);
    }

    /** Loads details for the selected user, or clears the panel when there is no selection.
     * @param current the selected user, or {@code null} if no user is selected
     * @throws RepositoryException if the friends or received requests cannot be read
     * @throws ServiceException if the selected user's details cannot be loaded
     */
    private void loadDetails(User current) {
        currentUserLabel.setText("Signed in as " + current.getUsername()
                + " · " + current.getFirstName() + " " + current.getLastName());

        loadFriends(current, friendsPage);
        requestsList.getSelectionModel().clearSelection();
        requestsList.getItems().setAll(requestService.getReceivedRequests(authenticatedUserId));
    }

    /** Loads the selected user's friends.
     * @param current the selected user whose friends are loaded, never {@code null}
     * @param pageNumber zero-based index of the requested friends page
     * @throws IllegalArgumentException if the requested page index is negative
     * @throws RepositoryException if the friends page cannot be read
     * @throws ServiceException if friends pagination is unavailable or the user
     *         no longer exists
     */
    private void loadFriends(User current, int pageNumber) {
        if (!service.supportsPaging()) {
            List<User> friends = service.getFriends(current.getId());
            friendsPage = 0;
            friendsList.getSelectionModel().clearSelection();
            friendsList.getItems().setAll(friends);
            friendsPageLabel.setText("All friends");
            previousFriends.setDisable(true);
            nextFriends.setDisable(true);
            return;
        }

        Page<User> page = service.getFriendsOnPage(
                current.getId(), new Pageable(pageNumber, pageSize));

        int totalPages = pageCount(page.totalNumberOfElements());
        if (pageNumber >= totalPages) {
            pageNumber = totalPages - 1;
            page = service.getFriendsOnPage(
                    current.getId(), new Pageable(pageNumber, pageSize));
        }
        friendsPage = pageNumber;

        friendsList.getSelectionModel().clearSelection();
        friendsList.getItems().setAll(page.elementsOnPage());

        friendsPageLabel.setText("Page " + (friendsPage + 1) + " of " + totalPages);
        previousFriends.setDisable(friendsPage == 0);
        nextFriends.setDisable(friendsPage + 1 >= totalPages);
    }

    /** Returns the visible page count, with one empty page for an empty result. */
    private int pageCount(int totalElements) {
        return Math.max(1, Math.ceilDiv(totalElements, pageSize));
    }

    /** Loads the previous page of users. */
    @FXML
    private void onPreviousUsers() {
        runAction(() -> loadUsers(usersPage - 1));
    }

    /** Loads the next page of users. */
    @FXML
    private void onNextUsers() {
        runAction(() -> loadUsers(usersPage + 1));
    }

    /** Loads the previous page of friends. */
    @FXML
    private void onPreviousFriends() {
        runAction(() -> loadFriends(requireCurrentUser(), friendsPage - 1));
    }

    /** Loads the next page of friends. */
    @FXML
    private void onNextFriends() {
        runAction(() -> loadFriends(requireCurrentUser(), friendsPage + 1));
    }

    /** Removes the friendship between the selected user and friend after confirmation. */
    @FXML
    private void onRemoveFriend() {
        User friend = friendsList.getSelectionModel().getSelectedItem();

        if (friend != null && MessageAlert.confirm(window(), "Remove friend",
                "Remove " + friend.getFirstName() + " " + friend.getLastName()
                        + " from your friends?")) {
            runAction(() -> service.removeFriendship(authenticatedUserId, friend.getId()));
        }
    }

    /** Opens the form for the selected user. */
    @FXML
    private void onEdit() {
        runAction(() -> {
            try {
                UserFormController.show(window(), service, requireCurrentUser());
            }
            catch (IOException e) {
                MessageAlert.error(window(), "Could not open the user form", e.getMessage());
            }
        });
    }

    /** Deletes the selected user after confirmation. */
    @FXML
    private void onDelete() {
        if (MessageAlert.confirm(window(), "Delete account",
                "Permanently delete your account?")) {
            runAction(() -> service.removeUser(authenticatedUserId));
        }
    }

    /** Sends an invitation from the selected user to the entered recipient ID. */
    @FXML
    private void onSend() {
        runAction(() -> {
            long toId;
            try {
                toId = Long.parseLong(recipientId.getText().trim());
            }
            catch (NumberFormatException e) {
                throw new IllegalArgumentException("Enter a numeric recipient ID.");
            }
            if (toId <= 0) {
                throw new IllegalArgumentException("The recipient ID must be positive.");
            }

            requestService.sendFriendRequest(authenticatedUserId, toId);
            recipientId.clear();
        });
    }

    /** Approves the selected incoming request. */
    @FXML
    private void onApprove() {
        answer(FriendRequestStatus.APPROVED);
    }

    /** Rejects the selected incoming request. */
    @FXML
    private void onReject() {
        answer(FriendRequestStatus.REJECTED);
    }

    /** Opens the reports window for the authenticated user. */
    @FXML
    private void onReports() {
        try {
            ReportController.show(window(), reportService, authenticatedUserId);
        }
        catch (IOException e) {
            MessageAlert.error(window(), "Could not open reports", e.getMessage());
        }
    }

    /** Sends the selected request's response to the service. */
    private void answer(FriendRequestStatus status) {
        FriendRequest request = requestsList.getSelectionModel().getSelectedItem();
        if (request != null) {
            runAction(() -> requestService.answerFriendRequest(
                    authenticatedUserId, request.getId(), status));
        }
    }


    /** Returns the selected user or reports a missing selection. */
    private User requireCurrentUser() {
        return authenticationService.findUser(authenticatedUserId)
                .orElseThrow(() -> new ServiceException("Your account no longer exists."));
    }

    /** Returns the main window for dialog ownership. */
    private Window window() {
        return usersTable.getScene().getWindow();
    }

    /** Displays errors raised by a UI operation. */
    private void runAction(Runnable action) {
        try {
            action.run();
        }
        catch (ValidationException | RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.error(window(), "Operation failed", e.getMessage());
        }
    }
}
