package ui;

import domain.User;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import repository.RepositoryException;
import service.ServiceException;
import service.SocialNetworkService;
import validation.ValidationException;

/** Edits an existing user or creates a new one using the same form. */
public final class UserFormController {
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;

    private SocialNetworkService service;
    private User user;

    /** Sets the service and the user to edit, or null for a new user. */
    public void setService(SocialNetworkService service, User user) {
        this.service = service;
        this.user = user;

        if (user != null) {
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
        }
    }

    /** Saves the form and leaves it open when validation or persistence fails. */
    @FXML
    private void onSave() {
        try {
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();

            if (user == null) {
                service.addUser(firstName, lastName);
            }
            else {
                service.updateUser(user.getId(), firstName, lastName);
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
}
