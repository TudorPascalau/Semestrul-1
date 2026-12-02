package seminar9.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import seminar9.domain.Movie;
import seminar9.service.MovieService;
import seminar9.util.Page;
import seminar9.util.Sort;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MovieController {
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

    private MovieService service;
    private int pageNumber = 0;
    private int totalPages = 1;
    private String lastSortedField;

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
    }

    @FXML
    private void onSortChanged() {
        if (service == null) return;   // fired while initializing the combo boxes

        String currentSortedField = sortFieldBox.getValue();
        if (currentSortedField != null && !currentSortedField.equals(lastSortedField)) {
            pageNumber = 0;
            lastSortedField = currentSortedField;
        }

        loadPage();

    }

    private Page<Movie> fetchPage() {
        String field = sortFieldBox.getValue();
        if ("id".equals(field))       // default order (by id) of the repository
            return service.findAllOnPage(pageNumber, PAGE_SIZE);
        return service.findAllOnPage(pageNumber, PAGE_SIZE,
                new Sort(field, "Ascending".equals(sortDirectionBox.getValue())));
    }

    public void setService(MovieService service) {
        this.service = service;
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
        if(selected != null) {
            openForm(selected, "Update movie");
        }
        movieTable.refresh();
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
        loadPage();
    }

    private void openForm(Movie movie, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/seminar9/movie-form-view.fxml"));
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
            dialog.showAndWait();
            if (controller.isSaved())
                loadPage();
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
        }
        catch (RuntimeException e) {
            Alerts.error(movieTable, "Database error", "Error while loading movies: " + e.getMessage());
        }

        pageLabel.setText("Page " + (pageNumber + 1) + "/" + totalPages);

        previousButton.setDisable(pageNumber == 0);
        nextButton.setDisable(pageNumber == totalPages - 1);

    }
}
