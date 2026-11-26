package ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

/** Displays consistent error and confirmation dialogs. */
public final class MessageAlert {
    private MessageAlert() {}

    /** Displays the specific error message. */
    public static void error(Window owner, String title, String message) {
        create(owner, Alert.AlertType.ERROR, title, message).showAndWait();
    }

    /** Returns true if the user confirms the operation. */
    public static boolean confirm(Window owner, String title, String message) {
        return create(owner, Alert.AlertType.CONFIRMATION, title, message)
                .showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    /** Creates a dialog attached to its owner when available. */
    private static Alert create(Window owner, Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        return alert;
    }
}
