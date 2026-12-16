package movie.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import movie.domain.Movie;
import movie.dto.MovieFilterDTO;
import movie.service.MovieService;
import movie.util.Page;
import movie.util.Sort;
import movie.util.event.EntityChangeEvent;
import movie.util.observer.Observer;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MovieController implements Observer<EntityChangeEvent<Movie>> {
    private static final int PAGE_SIZE = 3;

    @FXML private TableView<Movie> movieTable;
    @FXML private TableColumn<Movie, Long> idColumn;
    @FXML private TableColumn<Movie, String> titleColumn;
    @FXML private TableColumn<Movie, String> directorColumn;
    @FXML private TableColumn<Movie, Integer> yearColumn;
    @FXML private TableColumn<Movie, Integer> durationColumn;
    @FXML private Button previousButton;
    @FXML private Button nextButton;
    @FXML private Label pageLabel;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;
    @FXML private ComboBox<String> sortFieldBox;
    @FXML private ComboBox<String> sortDirectionBox;
    // filter
    @FXML private ComboBox<Integer> yearFilterBox;
    @FXML private TextField yearAfterFilterField;
    @FXML private TextField directorFilterField;
    @FXML private TextField titleFilterField;
    @FXML private TextField maxDurationFilterField;

    private MovieService service;
    private int pageNumber = 0;
    private int totalPages = 1;
    private final MovieFilterDTO movieFilter = new MovieFilterDTO();

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        titleColumn.setCellValueFactory(new PropertyValueFactory<>("title"));
        directorColumn.setCellValueFactory(new PropertyValueFactory<>("director"));
        yearColumn.setCellValueFactory(new PropertyValueFactory<>("year"));
        durationColumn.setCellValueFactory(new PropertyValueFactory<>("duration"));
        var noSelection = movieTable.getSelectionModel().selectedItemProperty().isNull();
        updateButton.disableProperty().bind(noSelection);
        deleteButton.disableProperty().bind(noSelection);

        sortFieldBox.getItems().setAll("id", "title", "director", "year", "duration");
        sortFieldBox.setValue("id");
        sortDirectionBox.getItems().setAll("Ascending", "Descending");
        sortDirectionBox.setValue("Ascending");
        sortDirectionBox.disableProperty().bind(sortFieldBox.valueProperty().isEqualTo("id"));

        // any change in a filter field reloads the movies (from page 1)
        yearFilterBox.valueProperty().addListener(o -> handleFilter());
        yearAfterFilterField.textProperty().addListener(o -> handleFilter());
        directorFilterField.textProperty().addListener(o -> handleFilter());
        titleFilterField.textProperty().addListener(o -> handleFilter());
        maxDurationFilterField.textProperty().addListener(o -> handleFilter());
    }

    /** Copies the GUI fields into the filter DTO (an empty field = no condition) and reloads. */
    private void handleFilter() {
        movieFilter.setYear(Optional.ofNullable(yearFilterBox.getValue()));
        movieFilter.setYearAfter(parseInt(yearAfterFilterField.getText()));
        movieFilter.setDirector(nonBlank(directorFilterField.getText()));
        movieFilter.setTitle(nonBlank(titleFilterField.getText()));
        movieFilter.setMaxDuration(parseInt(maxDurationFilterField.getText()));

        pageNumber = 0;
        loadPage();
    }

    private static Optional<String> nonBlank(String text) {
        return text == null || text.isBlank() ? Optional.empty() : Optional.of(text.trim());
    }

    private static Optional<Integer> parseInt(String text) {
        try {
            return Optional.of(Integer.parseInt(text.trim()));
        } catch (NumberFormatException e) {   // empty or not a number -> no condition
            return Optional.empty();
        }
    }

    @FXML
    private void onClearFilter() {
        yearFilterBox.setValue(null);
        yearAfterFilterField.clear();
        directorFilterField.clear();
        titleFilterField.clear();
        maxDurationFilterField.clear();
    }

    @FXML
    private void onSortChanged() {
        if (service == null) return;   // fired while initializing the combo boxes
        pageNumber = 0;
        loadPage();
    }

    private Page<Movie> fetchPage() {
        String field = sortFieldBox.getValue();
        Sort sort = "id".equals(field) ? null       // null = default order (by id)
                : new Sort(field, "Ascending".equals(sortDirectionBox.getValue()));
        return service.findAllOnPage(pageNumber, PAGE_SIZE, sort, movieFilter);
    }

    public void setService(MovieService service) {
        this.service = service;
        List<Integer> years = new ArrayList<>(service.getYears());
        years.add(0, null);                       // first item: no year selected
        yearFilterBox.getItems().setAll(years);
        service.addObserver(this);                // from now on the table is refreshed by the service
        loadPage();
    }

    /**
     * Called by the service after a movie was added, updated or deleted
     * (from this window or from any other window).
     *
     * @param event - what happened and to which movie
     */
    @Override
    public void update(EntityChangeEvent<Movie> event) {
        loadPage();
    }

    @FXML
    private void onPrevious() {
        pageNumber--;
        loadPage();
    }

    @FXML
    private void onNext() {
        pageNumber++;
        loadPage();
    }

    @FXML
    private void onAdd() {
        openForm(null, "Add movie");
    }

    @FXML
    private void onUpdate() {
        Movie selected = movieTable.getSelectionModel().getSelectedItem();
        if (selected != null)
            openForm(selected, "Update movie");
    }

    @FXML
    private void onDelete() {
        Movie selected = movieTable.getSelectionModel().getSelectedItem();
        if (selected == null)
            return;
        if (!Alerts.confirm(movieTable, "Delete movie",
                "Delete \"" + selected.getTitle() + "\" (id " + selected.getId() + ")?"))
            return;
        try {
            service.deleteMovie(selected.getId());
        } catch (RuntimeException e) {
            Alerts.error(movieTable, "Delete failed", "Error while deleting: " + e.getMessage());
            return;
        }
        Alerts.info(movieTable, "Movie deleted", "\"" + selected.getTitle() + "\" was deleted.");
        // no loadPage() here: the service notifies this window (update)
    }

    private void openForm(Movie movie, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/movie/movie-form-view.fxml"));
            Stage dialog = new Stage();
            dialog.setScene(new Scene(loader.load()));
            MovieFormController controller = loader.getController();
            controller.setService(service, movie);
            Stage owner = (Stage) movieTable.getScene().getWindow();
            dialog.initOwner(owner);
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.getIcons().setAll(owner.getIcons());
            dialog.setTitle(title);
            dialog.setResizable(false);
            dialog.showAndWait();   // after saving, the service notifies this window (update)
        } catch (IOException e) {
            Alerts.error(movieTable, "Error", "Cannot open the form: " + e.getMessage());
        }
    }

    private void loadPage() {
        try {
            Page<Movie> page = fetchPage();
            totalPages = Math.max(1, (page.getTotalNumberOfElements() + PAGE_SIZE - 1) / PAGE_SIZE);
            if (pageNumber >= totalPages) {   // e.g. the last movie of the last page was deleted
                pageNumber = totalPages - 1;
                page = fetchPage();
            }
            List<Movie> movies = new ArrayList<>();
            page.getElementsOnPage().forEach(movies::add);
            movieTable.setItems(FXCollections.observableList(movies));
            // Entity.equals compares only the ids: an updated movie "equals" the old one,
            // so the cells are not redrawn by themselves -> force the redraw
            movieTable.refresh();
        } catch (RuntimeException e) {
            Alerts.error(movieTable, "Database error", "Error while loading movies: " + e.getMessage());
        }
        pageLabel.setText("Page " + (pageNumber + 1) + " / " + totalPages);
        previousButton.setDisable(pageNumber == 0);
        nextButton.setDisable(pageNumber >= totalPages - 1);
    }
}
