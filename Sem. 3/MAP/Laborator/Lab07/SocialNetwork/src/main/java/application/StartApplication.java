package application;

import config.ConfigLoader;
import domain.User;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import repository.RepositoryException;
import repository.factory.RepositoryFactory;
import service.CommunityAnalyzer;
import service.ServiceException;
import service.SocialNetworkService;
import ui.MainController;
import ui.MessageAlert;
import validation.FriendshipValidator;
import validation.UserValidator;
import validation.ValidationException;
import validation.Validator;

import java.io.IOException;
import java.util.Properties;

/** Starts the JavaFX social network and injects its service into the main controller. */
public class StartApplication extends Application {

    /**
     * Loads configuration, creates repositories and opens the main view.
     * Unregisters the main controller from the service when the window is hidden.
     * @param stage primary JavaFX window
     */
    @Override
    public void start(Stage stage) {
        try {
            Properties properties = ConfigLoader.load("src/main/resources/config.properties");
            RepositoryFactory factory = new RepositoryFactory(properties);

            Validator<User> userValidator = new UserValidator().andThen(user -> {
                if (user.getFirstName().length() > 15 || user.getLastName().length() > 15) {
                    throw new ValidationException(
                            "First and last names must not exceed 15 characters.");
                }
            });

            var friendshipRepository = factory.createFriendshipRepository(new FriendshipValidator());
            var service = new SocialNetworkService(
                    factory.createUserRepository(userValidator),
                    friendshipRepository,
                    new CommunityAnalyzer(),
                    factory.createFriendRequestRepository(friendshipRepository));

            int pageSize = service.supportsPaging() ? ConfigLoader.readPageSize(properties) : 0;

            FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("/ui/main-view.fxml"));
            stage.setScene(new Scene(loader.load()));

            MainController controller = loader.getController();
            controller.setService(service, pageSize);

            stage.setOnHidden(event -> service.removeObserver(controller));
            stage.setTitle("Social Network");
            stage.show();
        }
        catch (IOException e) {
            MessageAlert.error(null, "Loading error", e.getMessage());
        }
        catch (ValidationException | RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.error(null, "Startup error", e.getMessage());
        }
    }

    /** Launches the JavaFX runtime. */
    public static void main(String[] args) {
        launch(args);
    }
}
