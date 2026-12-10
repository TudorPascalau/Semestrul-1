package ui;

import domain.User;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;
import repository.RepositoryException;
import service.*;
import validation.ValidationException;

import java.io.IOException;

public final class LoginController {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;

    private SocialNetworkService service;
    private FriendRequestService requestService;
    private AuthenticationService authenticationService;
    private ReportService reportService;
    private int pageSize;

    /**
     * Provides the services used by sign-in, sign-up and the account windows.
     * @param service service for account creation and network operations
     * @param requestService service for friend request operations in account windows
     * @param authenticationService service that verifies sign-in credentials
     * @param reportService service used to generate reports in account windows
     * @param pageSize maximum number of entries per page, or zero when paging is disabled
     */
    public void setServices(SocialNetworkService service,
                            FriendRequestService requestService,
                            AuthenticationService authenticationService,
                            ReportService reportService,
                            int pageSize) {
        this.service = service;
        this.requestService = requestService;
        this.authenticationService = authenticationService;
        this.reportService = reportService;
        this.pageSize = pageSize;
    }

    @FXML
    private void onLogin() {
        try {
            User user = authenticationService.authenticate(
                    usernameField.getText(), passwordField.getText());
            openAccountWindow(user);
            usernameField.clear();
            usernameField.requestFocus();
        }
        catch (IOException | ServiceException | RepositoryException
               | ValidationException | IllegalArgumentException e) {
            MessageAlert.error(window(), "Sign in failed", e.getMessage());
        }
        finally {
            passwordField.clear();
        }
    }

    @FXML
    private void onSignUp() {
        try {
            UserFormController.show(window(), service, null);
        }
        catch (IOException e) {
            MessageAlert.error(window(), "Could not open sign up", e.getMessage());
        }
    }

    private void openAccountWindow(User user) throws IOException {
        FXMLLoader loader = new FXMLLoader(
                LoginController.class.getResource("/ui/main-view.fxml"));

        Stage account = new Stage();
        account.initOwner(window());
        account.setScene(new Scene(loader.load()));
        account.setTitle("Social Network");

        MainController controller = loader.getController();
        account.setOnHidden(event -> {
            service.removeObserver(controller);
            requestService.removeObserver(controller);
        });

        controller.setService(service, requestService, authenticationService, reportService, pageSize, user.getId());
        account.show();
    }

    private Window window() {
        return usernameField.getScene().getWindow();
    }
}
