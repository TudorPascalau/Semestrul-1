package ui;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.User;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import repository.RepositoryException;
import service.AuthenticationService;
import service.FriendRequestService;
import service.ServiceException;
import service.SocialNetworkService;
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
    @FXML private Button editButton;
    @FXML private Button deleteButton;

    @FXML private VBox detailsPane;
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
    private int pageSize;
    private int usersPage;
    private int friendsPage;
    private boolean refreshingUsers;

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
        detailsPane.disableProperty().bind(noUserSelected);
        editButton.disableProperty().bind(noUserSelected);
        deleteButton.disableProperty().bind(noUserSelected);
        removeFriendButton.disableProperty().bind(
                friendsList.getSelectionModel().selectedItemProperty().isNull());

        selectedUser.addListener((observable, oldUser, newUser) -> {
            onSelectedUserChanged(newUser);
        });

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

    /** Resets friend page for a new selected user. */
    private void onSelectedUserChanged(User newUser) {
        if (refreshingUsers) {
            return;
        }

        friendsPage = 0;
        recipientId.clear();
        runAction(() -> loadDetails(newUser));
    }

    private String formatRequest(FriendRequest request) {
        return "#%s · From #%s · %s · %s".formatted(
                request.getId(),
                request.getFrom(),
                request.getStatus(),
                request.getDate().format(DATE_FORMAT));
    }

    /**
     * Loads the initial view and registers this controller as an observer of the service.
     *
     * @param service               service that supplies data and publishes network changes
     * @param authenticationService
     * @param pageSize              number of entries per user or friend page
     */
    public void setService(SocialNetworkService service, FriendRequestService requestService, AuthenticationService authenticationService, int pageSize) {
        this.service = service;
        this.pageSize = pageSize;
        this.requestService = requestService;
        loadUsers(usersPage);
        service.addObserver(this);
        requestService.addObserver(this);
    }

    /**
     * Handles a service notification by reloading the current user page and the selected user's
     * friends and received requests if the selection is still available.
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

        var selection = usersTable.getSelectionModel();
        User selected = selection.getSelectedItem();

        // Reload the details once, after restoring the selection.
        refreshingUsers = true;
        try {
            selection.clearSelection();
            usersTable.getItems().setAll(users);

            int selectedIndex = selected == null ? -1 : usersTable.getItems().indexOf(selected);
            if (selectedIndex >= 0) {
                selection.select(selectedIndex);
            }
        }
        finally {
            refreshingUsers = false;
        }

        User current = selection.getSelectedItem();
        if (current == null) {
            friendsPage = 0;
            recipientId.clear();
        }

        loadDetails(current);
    }

    /** Loads details for the selected user, or clears the panel when there is no selection.
     * @param current the selected user, or {@code null} if no user is selected
     * @throws RepositoryException if the friends or received requests cannot be read
     * @throws ServiceException if the selected user's details cannot be loaded
     */
    private void loadDetails(User current) {
        if (current == null) {
            friendsList.getItems().clear();
            requestsList.getItems().clear();
            currentUserLabel.setText("Select a user");
            friendsPageLabel.setText(service.supportsPaging() ? "Page 1 of 1" : "");
            previousFriends.setDisable(true);
            nextFriends.setDisable(true);
            return;
        }

        currentUserLabel.setText("Selected user: " + current.getFirstName()
                + " " + current.getLastName() + " (#" + current.getId() + ")");

        loadFriends(current, friendsPage);
        requestsList.getSelectionModel().clearSelection();
        requestsList.getItems().setAll(requestService.getReceivedRequests(current.getId()));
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
        User current = usersTable.getSelectionModel().getSelectedItem();
        User friend = friendsList.getSelectionModel().getSelectedItem();
        if (current == null || friend == null) {
            return;
        }
        if (MessageAlert.confirm(window(), "Remove friend",
                "Remove the friendship between " + current.getFirstName() + " " + current.getLastName()
                        + " and " + friend.getFirstName() + " " + friend.getLastName() + "?")) {
            runAction(() -> service.removeFriendship(current.getId(), friend.getId()));
        }
    }

    /** Opens an empty user form. */
    @FXML
    private void onAdd() {
        openUserForm(null);
    }

    /** Opens the form for the selected user. */
    @FXML
    private void onEdit() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openUserForm(selected);
        }
    }

    /** Deletes the selected user after confirmation. */
    @FXML
    private void onDelete() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected != null && MessageAlert.confirm(window(), "Delete user",
                "Delete user #" + selected.getId() + "?")) {
            runAction(() -> service.removeUser(selected.getId()));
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

            requestService.sendFriendRequest(requireCurrentUser().getId(), toId);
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

    /** Sends the selected request's response to the service. */
    private void answer(FriendRequestStatus status) {
        User current = usersTable.getSelectionModel().getSelectedItem();
        FriendRequest request = requestsList.getSelectionModel().getSelectedItem();
        if (current != null && request != null) {
            runAction(() -> requestService.answerFriendRequest(current.getId(), request.getId(), status));
        }
    }

    /** Loads the shared add/edit form in a separate modal window. */
    private void openUserForm(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(MainController.class.getResource("/ui/user-form.fxml"));
            Stage form = new Stage();

            form.initOwner(window());
            form.initModality(Modality.WINDOW_MODAL);
            form.setScene(new Scene(loader.load()));
            form.setTitle(user == null ? "Add user" : "Edit user");

            UserFormController controller = loader.getController();
            controller.setService(service, user);
            form.showAndWait();
        }
        catch (IOException e) {
            MessageAlert.error(window(), "Could not open the user form", e.getMessage());
        }
    }

    /** Returns the selected user or reports a missing selection. */
    private User requireCurrentUser() {
        User current = usersTable.getSelectionModel().getSelectedItem();
        if (current == null) {
            throw new IllegalArgumentException("Select a user.");
        }
        return current;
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
