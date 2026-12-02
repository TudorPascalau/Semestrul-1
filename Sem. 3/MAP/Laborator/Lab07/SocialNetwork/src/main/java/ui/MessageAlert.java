package ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

/** Displays consistent error and confirmation dialogs. */
public final class MessageAlert {
    private static final ButtonType OK = new ButtonType("OK", ButtonData.OK_DONE);
    private static final ButtonType CANCEL = new ButtonType("Cancel", ButtonData.CANCEL_CLOSE);

    private MessageAlert() {}

    /** Displays the specific error message. */
    public static void error(Window owner, String title, String message) {
        create(owner, Alert.AlertType.ERROR, title, message, OK).showAndWait();
    }

    /** Returns true if the user confirms the operation. */
    public static boolean confirm(Window owner, String title, String message) {
        return create(owner, Alert.AlertType.CONFIRMATION, title, message, OK, CANCEL)
                .showAndWait().filter(OK::equals).isPresent();
    }

    /** Creates a dialog attached to its owner when available. */
    private static Alert create(Window owner, Alert.AlertType type, String title, String message,
                                ButtonType... buttons) {
        Alert alert = new Alert(type, message, buttons);
        alert.getDialogPane().getStylesheets().add(
                MessageAlert.class.getResource("/ui/style.css").toExternalForm());
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(null);
        return alert;
    }
}
