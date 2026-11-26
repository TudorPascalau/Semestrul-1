package ui;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.User;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import repository.RepositoryException;
import service.ServiceException;
import service.SocialNetworkService;
import util.observer.Observer;
import util.paging.Page;
import util.paging.Pageable;
import validation.ValidationException;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** Shows paged users, their friends and received friend requests and observes service changes. */
public final class MainController implements Observer {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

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
    @FXML private ListView<FriendRequest> requestsList;
    @FXML private Button approveButton;
    @FXML private Button rejectButton;
    @FXML private TextField recipientId;

    private final ObservableList<User> users = FXCollections.observableArrayList();
    private final ObservableList<User> friends = FXCollections.observableArrayList();
    private final ObservableList<FriendRequest> requests = FXCollections.observableArrayList();

    private SocialNetworkService service;
    private int pageSize;
    private int usersPage;
    private int friendsPage;
    private boolean refreshingUsers;

    /** Connects controls to their models and installs the selection listener. */
    @FXML
    private void initialize() {
        usersTable.setItems(users);
        friendsList.setItems(friends);
        requestsList.setItems(requests);

        idColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getId()));
        firstNameColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getFirstName()));
        lastNameColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getLastName()));

        requestsList.setCellFactory(list -> new ListCell<>() {
            /** Displays the sender ID, status and sending time. */
            @Override
            protected void updateItem(FriendRequest request, boolean empty) {
                super.updateItem(request, empty);
                setText(empty || request == null ? null
                        : "#" + request.getId() + " · De la #" + request.getFrom()
                        + " · " + request.getStatus() + " · "
                        + request.getDate().format(DATE_FORMAT));
            }
        });

        var selectedUser = usersTable.getSelectionModel().selectedItemProperty();
        detailsPane.disableProperty().bind(selectedUser.isNull());
        editButton.disableProperty().bind(selectedUser.isNull());
        deleteButton.disableProperty().bind(selectedUser.isNull());

        var selectedRequest = requestsList.getSelectionModel().selectedItemProperty();
        var cannotAnswer = Bindings.createBooleanBinding(() -> {
            FriendRequest request = selectedRequest.get();
            return request == null || request.getStatus() != FriendRequestStatus.PENDING;
        }, selectedRequest);
        approveButton.disableProperty().bind(cannotAnswer);
        rejectButton.disableProperty().bind(cannotAnswer);

        selectedUser.addListener((observable, oldUser, newUser) -> {
            if (!refreshingUsers) {
                friendsPage = 0;
                recipientId.clear();
                runAction(this::refreshDetails);
            }
        });
    }

    /**
     * Loads the initial view and registers this controller as an observer of the service.
     * @param service service that supplies data and publishes network changes
     * @param pageSize number of entries per user or friend page
     */
    public void setService(SocialNetworkService service, int pageSize) {
        this.service = service;
        this.pageSize = pageSize;
        refresh();
        service.addObserver(this);
    }

    /**
     * Handles a service notification by reloading the current user page and the selected user's
     * friends and received requests if the selection is still available.
     */
    @Override
    public void update() {
        runAction(this::refresh);
    }

    /** Reloads the current user page and restores the selected user if still visible. */
    private void refresh() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        Long selectedId = selected == null ? null : selected.getId();

        Page<User> page = service.getUsersOnPage(new Pageable(usersPage, pageSize));
        int totalPages = pageCount(page.totalNumberOfElements());
        if (usersPage >= totalPages) {
            usersPage = totalPages - 1;
            page = service.getUsersOnPage(new Pageable(usersPage, pageSize));
        }

        refreshingUsers = true;
        try {
            usersTable.getSelectionModel().clearSelection();
            users.setAll(page.elementsOnPage());
            for (User user : users) {
                if (Objects.equals(user.getId(), selectedId)) {
                    usersTable.getSelectionModel().select(user);
                    break;
                }
            }
        } finally {
            refreshingUsers = false;
        }

        usersPageLabel.setText("Pagina " + (usersPage + 1) + " din " + totalPages);
        previousUsers.setDisable(usersPage == 0);
        nextUsers.setDisable(usersPage + 1 >= totalPages);

        if (usersTable.getSelectionModel().getSelectedItem() == null) {
            friendsPage = 0;
            recipientId.clear();
        }
        refreshDetails();
    }

    /** Reloads the selected user's friends and received requests. */
    private void refreshDetails() {
        User current = usersTable.getSelectionModel().getSelectedItem();
        if (current == null) {
            friends.clear();
            requests.clear();
            currentUserLabel.setText("Selectează un utilizator");
            friendsPageLabel.setText("Pagina 1 din 1");
            previousFriends.setDisable(true);
            nextFriends.setDisable(true);
            return;
        }

        currentUserLabel.setText("Utilizator curent: " + current.getFirstName()
                + " " + current.getLastName() + " (#" + current.getId() + ")");

        Page<User> page = service.getFriendsOnPage(
                current.getId(), new Pageable(friendsPage, pageSize));
        int totalPages = pageCount(page.totalNumberOfElements());
        if (friendsPage >= totalPages) {
            friendsPage = totalPages - 1;
            page = service.getFriendsOnPage(
                    current.getId(), new Pageable(friendsPage, pageSize));
        }

        friends.setAll(page.elementsOnPage());
        friendsPageLabel.setText("Pagina " + (friendsPage + 1) + " din " + totalPages);
        previousFriends.setDisable(friendsPage == 0);
        nextFriends.setDisable(friendsPage + 1 >= totalPages);

        requestsList.getSelectionModel().clearSelection();
        requests.setAll(service.getReceivedRequests(current.getId()));
    }

    /** Returns the visible page count, with one empty page for an empty result. */
    private int pageCount(int totalElements) {
        return Math.max(1, Math.ceilDiv(totalElements, pageSize));
    }

    /** Loads the previous page of users. */
    @FXML
    private void onPreviousUsers() {
        usersPage--;
        runAction(this::refresh);
    }

    /** Loads the next page of users. */
    @FXML
    private void onNextUsers() {
        usersPage++;
        runAction(this::refresh);
    }

    /** Loads the previous page of friends. */
    @FXML
    private void onPreviousFriends() {
        friendsPage--;
        runAction(this::refreshDetails);
    }

    /** Loads the next page of friends. */
    @FXML
    private void onNextFriends() {
        friendsPage++;
        runAction(this::refreshDetails);
    }

    /** Opens an empty user form. */
    @FXML
    private void onAdd() {
        openUserForm(null);
    }

    /** Opens the form for the selected user. */
    @FXML
    private void onEdit() {
        runAction(() -> openUserForm(requireCurrentUser()));
    }

    /** Deletes the selected user after confirmation. */
    @FXML
    private void onDelete() {
        runAction(() -> {
            User current = requireCurrentUser();
            if (MessageAlert.confirm(window(), "Ștergere utilizator",
                    "Ștergi utilizatorul #" + current.getId() + "?")) {
                service.removeUser(current.getId());
            }
        });
    }

    /** Sends an invitation from the selected user to the entered recipient ID. */
    @FXML
    private void onSend() {
        runAction(() -> {
            long toId;
            try {
                toId = Long.parseLong(recipientId.getText().trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Introdu un ID numeric pentru destinatar.");
            }
            if (toId <= 0) {
                throw new IllegalArgumentException("ID-ul destinatarului trebuie să fie pozitiv.");
            }

            service.sendFriendRequest(requireCurrentUser().getId(), toId);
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
        runAction(() -> {
            FriendRequest request = requestsList.getSelectionModel().getSelectedItem();
            if (request == null) {
                throw new IllegalArgumentException("Selectează o cerere.");
            }
            service.answerFriendRequest(requireCurrentUser().getId(), request.getId(), status);
        });
    }

    /** Loads the shared add/edit form in a separate modal window. */
    private void openUserForm(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    MainController.class.getResource("/ui/user-form.fxml"));
            Stage form = new Stage();
            form.initOwner(window());
            form.initModality(Modality.WINDOW_MODAL);
            form.setScene(new Scene(loader.load()));
            form.setTitle(user == null ? "Adaugă utilizator" : "Editează utilizator");
            UserFormController controller = loader.getController();
            controller.setService(service, user);
            form.showAndWait();
        } catch (IOException e) {
            MessageAlert.error(window(), "Eroare la deschiderea formularului", e.getMessage());
        }
    }

    /** Returns the selected user or reports a missing selection. */
    private User requireCurrentUser() {
        User current = usersTable.getSelectionModel().getSelectedItem();
        if (current == null) {
            throw new IllegalArgumentException("Selectează un utilizator.");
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
        } catch (ValidationException | RepositoryException | ServiceException
                 | IllegalArgumentException e) {
            MessageAlert.error(window(), "Operație nereușită", e.getMessage());
        }
    }
}
