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

    /** Displays the specific error message.
     * @param owner the window that owns the dialog, or {@code null} for an unowned dialog
     * @param title the text shown in the dialog's title bar
     * @param message the error message shown in the dialog body
     */
    public static void error(Window owner, String title, String message) {
        create(owner, Alert.AlertType.ERROR, title, message, OK).showAndWait();
    }

    /** Returns true if the user confirms the operation.
     * @param owner the window that owns the dialog, or null for an unowned dialog
     * @param title the text shown in the dialog's title bar
     * @param message the question shown in the dialog body
     * @return true if the user selects OK, or false otherwise
     */
    public static boolean confirm(Window owner, String title, String message) {
        return create(owner, Alert.AlertType.CONFIRMATION, title, message, OK, CANCEL)
                .showAndWait().filter(OK::equals).isPresent();
    }

    /** Creates a dialog attached to its owner when available. */
    private static Alert create(Window owner, Alert.AlertType type, String title, String message, ButtonType... buttons) {
        Alert alert = new Alert(type, message, buttons);

        var stylesheet = MessageAlert.class.getResource("/ui/style.css");
        if (stylesheet != null) {
            alert.getDialogPane().getStylesheets().add(stylesheet.toExternalForm());
        }

        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(null);
        return alert;
    }

    /**
     * Displays an informational message and waits for dismissal.
     * @param owner window that owns the dialog, or {@code null} for an unowned dialog
     * @param title title of the dialog
     * @param message text shown in the dialog
     */
    public static void info(Window owner, String title, String message) {
        create(owner, Alert.AlertType.INFORMATION, title, message, OK).showAndWait();
    }
}
