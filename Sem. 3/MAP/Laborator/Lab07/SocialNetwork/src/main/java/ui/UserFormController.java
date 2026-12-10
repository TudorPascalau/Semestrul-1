package ui;

import domain.User;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import repository.RepositoryException;
import service.ServiceException;
import service.SocialNetworkService;
import validation.ValidationException;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.PasswordField;
import javafx.stage.Modality;
import javafx.stage.Window;

import java.io.IOException;

/** Edits an existing user or creates a new one using the same form. */
public final class UserFormController {
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;

    private SocialNetworkService service;
    private User user;

    /**
     * Configures the form and fills in the existing account details when editing.
     * @param service service used to create or update an account
     * @param user account to edit, or {@code null} to create a new account
     */
    public void setService(SocialNetworkService service, User user) {
        this.service = service;
        this.user = user;

        if (user != null) {
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
            usernameField.setText(user.getUsername());
            passwordField.setPromptText("Leave empty to keep the current password");
        }
    }

    /** Saves the form and leaves it open when validation or persistence fails. */
    @FXML
    private void onSave() {
        try {
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            String username = usernameField.getText();
            String password = passwordField.getText();

            if (user == null) {
                service.addUser(firstName, lastName, username, password);
            }
            else {
                service.updateUser(user.getId(), firstName, lastName, username, password);
            }
            onCancel();
        }
        catch (ValidationException | RepositoryException | ServiceException
                 | IllegalArgumentException e) {
            MessageAlert.error(firstNameField.getScene().getWindow(),
                    "Could not save the user", e.getMessage());
        }
    }

    /** Closes the modal form. */
    @FXML
    private void onCancel() {
        ((Stage) firstNameField.getScene().getWindow()).close();
    }

    /**
     * Opens the account form and waits for it to close.
     * @param owner window that owns the form
     * @param service service used to create or update an account
     * @param user account to edit, or {@code null} to sign up
     * @throws IOException if the form view cannot be loaded
     */
    @FXML
    public static void show(Window owner, SocialNetworkService service, User user)
            throws IOException {
        FXMLLoader loader = new FXMLLoader(
                UserFormController.class.getResource("/ui/user-form.fxml"));

        Stage form = new Stage();
        form.initOwner(owner);
        form.initModality(Modality.WINDOW_MODAL);
        form.setTitle(user == null ? "Sign up" : "Update account");
        form.setScene(new Scene(loader.load()));

        UserFormController controller = loader.getController();
        controller.setService(service, user);
        form.showAndWait();
    }
}
