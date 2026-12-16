package movie;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import movie.controller.CashierController;
import movie.controller.MovieController;
import movie.controller.ReportsController;
import movie.domain.Movie;
import movie.domain.validators.MovieValidator;
import movie.repository.MovieRepository;
import movie.repository.Repository;
import movie.repository.factory.RepositoryFactory;
import movie.service.MovieService;
import movie.service.ReportService;
import movie.service.ScreeningService;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MovieApp extends Application {
    private static final int CASHIERS = 2;

    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    @Override
    public void start(Stage stage) throws IOException {
        RepositoryFactory factory = new RepositoryFactory(loadProperties());
        MovieService movieService = new MovieService(createMovieRepository(factory), new MovieValidator());
        // one service for all the cashier windows: they all observe the same object
        ScreeningService screeningService = new ScreeningService(factory.createScreeningRepository(), executor);
        ReportService reportService = new ReportService(factory.createScreeningRepository());

        FXMLLoader loader = new FXMLLoader(MovieApp.class.getResource("movie-view.fxml"));
        stage.setScene(new Scene(loader.load()));
        MovieController controller = loader.getController();
        controller.setService(movieService);
        stage.setTitle("Cinema");
        stage.getIcons().add(new Image(MovieApp.class.getResourceAsStream("cinema-logo.png")));
        stage.setOnHidden(e -> Platform.exit());   // closing the main window closes the application
        stage.show();

        for (int i = 1; i <= CASHIERS; i++)
            openCashierWindow("Cashier " + i, screeningService, stage);
        openReportsWindow(reportService, screeningService, movieService, stage);
    }

    /**
     * Called by JavaFX when the application closes: no new sales; the ones in progress may finish.
     */
    @Override
    public void stop() {
        executor.shutdown();
    }

    private void openCashierWindow(String title, ScreeningService service, Stage owner) throws IOException {
        FXMLLoader loader = new FXMLLoader(MovieApp.class.getResource("cashier-view.fxml"));
        Stage stage = new Stage();
        stage.setScene(new Scene(loader.load()));
        CashierController controller = loader.getController();
        controller.setService(service);
        stage.setOnCloseRequest(e -> controller.dispose());   // unsubscribe when the window is closed
        stage.setTitle(title);
        stage.getIcons().setAll(owner.getIcons());
        stage.show();
    }

    private void openReportsWindow(ReportService reports, ScreeningService screenings, MovieService movies,
                                   Stage owner) throws IOException {
        FXMLLoader loader = new FXMLLoader(MovieApp.class.getResource("reports-view.fxml"));
        Stage stage = new Stage();
        stage.setScene(new Scene(loader.load()));
        ReportsController controller = loader.getController();
        controller.setServices(reports, screenings, movies);
        stage.setOnCloseRequest(e -> controller.dispose());   // unsubscribe from both services
        stage.setTitle("Reports");
        stage.getIcons().setAll(owner.getIcons());
        stage.show();
    }

    private static Properties loadProperties() throws IOException {
        Properties props = new Properties();
        try (InputStream in = MovieApp.class.getResourceAsStream("/config.properties")) {
            props.load(in);
        }
        return props;
    }

    private static MovieRepository createMovieRepository(RepositoryFactory factory) {
        Repository<Long, Movie> repo = factory.createMovieRepository();
        if (!(repo instanceof MovieRepository movieRepo))
            throw new IllegalStateException("Filtering and pagination require repository.type=DATABASE");
        return movieRepo;
    }
}
