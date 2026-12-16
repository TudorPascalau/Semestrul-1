package movie.controller;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import movie.domain.Movie;
import movie.domain.Screening;
import movie.dto.report.DirectorIncome;
import movie.dto.report.MovieTickets;
import movie.service.MovieService;
import movie.service.ReportService;
import movie.service.ScreeningService;
import movie.util.event.EntityChangeEvent;
import movie.util.observer.Observer;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * The reports window. It observes two services: ScreeningService (a sale) and MovieService (e.g. a renamed movie).
 * A class cannot implement both Observer&lt;EntityChangeEvent&lt;Screening&gt;&gt; and
 * Observer&lt;EntityChangeEvent&lt;Movie&gt;&gt; (type erasure), so it subscribes with two lambdas,
 * kept in fields to be able to unsubscribe them when the window is closed.
 */
public class ReportsController {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    // R1
    @FXML private DatePicker fromPicker;
    @FXML private DatePicker toPicker;
    @FXML private TableView<Screening> periodTable;
    @FXML private TableColumn<Screening, String> periodMovieColumn;
    @FXML private TableColumn<Screening, String> periodDateColumn;
    @FXML private TableColumn<Screening, String> periodHallColumn;
    @FXML private TableColumn<Screening, String> periodSoldColumn;
    // R2
    @FXML private Spinner<Integer> topSpinner;
    @FXML private TableView<MovieTickets> topTable;
    @FXML private TableColumn<MovieTickets, String> topMovieColumn;
    @FXML private TableColumn<MovieTickets, String> topTicketsColumn;
    // R3
    @FXML private TableView<DirectorIncome> directorTable;
    @FXML private TableColumn<DirectorIncome, String> directorColumn;
    @FXML private TableColumn<DirectorIncome, String> incomeColumn;
    // R4
    @FXML private PieChart hallChart;
    @FXML private BarChart<String, Number> monthChart;

    private ReportService reportService;
    private ScreeningService screeningService;
    private MovieService movieService;

    // the observers: both only recompute the reports, on the JavaFX thread
    private final Observer<EntityChangeEvent<Screening>> screeningObserver = e -> Platform.runLater(this::refresh);
    private final Observer<EntityChangeEvent<Movie>> movieObserver = e -> Platform.runLater(this::refresh);

    @FXML
    private void initialize() {
        periodMovieColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMovie().getTitle()));
        periodDateColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDateTime().format(FORMAT)));
        periodHallColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getHall()));
        periodSoldColumn.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getSoldTickets() + " / " + c.getValue().getCapacity()));
        topMovieColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().movie().getTitle()));
        topTicketsColumn.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().tickets())));
        directorColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().director()));
        incomeColumn.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f", c.getValue().income())));

        // default period: the current month and the next one
        LocalDate first = LocalDate.now().withDayOfMonth(1);
        fromPicker.setValue(first);
        toPicker.setValue(first.plusMonths(2).minusDays(1));
        topSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 20, 5));

        // a new period or a new N recomputes only that report
        fromPicker.valueProperty().addListener(o -> loadPeriod());
        toPicker.valueProperty().addListener(o -> loadPeriod());
        topSpinner.valueProperty().addListener(o -> loadTop());
    }

    /**
     * @param reportService    - computes the reports
     * @param screeningService - observed: a sale changes the reports
     * @param movieService     - observed: a movie change (e.g. title) changes the reports
     */
    public void setServices(ReportService reportService, ScreeningService screeningService, MovieService movieService) {
        this.reportService = reportService;
        this.screeningService = screeningService;
        this.movieService = movieService;
        screeningService.addObserver(screeningObserver);
        movieService.addObserver(movieObserver);
        refresh();
    }

    /**
     * Called when the window is closed: unsubscribes from both services.
     */
    public void dispose() {
        screeningService.removeObserver(screeningObserver);
        movieService.removeObserver(movieObserver);
    }

    private void refresh() {
        try {
            loadPeriod();
            loadTop();
            directorTable.setItems(FXCollections.observableList(reportService.incomeByDirector()));
            loadCharts();
        } catch (RuntimeException e) {
            Alerts.error(periodTable, "Database error", "Error while computing the reports: " + e.getMessage());
        }
    }

    private void loadPeriod() {
        if (reportService == null || fromPicker.getValue() == null || toPicker.getValue() == null)
            return;
        try {
            periodTable.setItems(FXCollections.observableList(reportService.screeningsBetween(
                    fromPicker.getValue().atStartOfDay(), toPicker.getValue().atTime(23, 59, 59))));
            periodTable.refresh();   // same ids, new sold tickets -> force the redraw
        } catch (IllegalArgumentException e) {
            periodTable.setItems(FXCollections.observableArrayList());   // e.g. "from" after "to"
        }
    }

    private void loadTop() {
        if (reportService == null)
            return;
        topTable.setItems(FXCollections.observableList(reportService.topMovies(topSpinner.getValue())));
    }

    private void loadCharts() {
        hallChart.getData().setAll(reportService.occupancyByHall().stream()
                .map(h -> new PieChart.Data(String.format("%s (%.0f%%)", h.hall(), h.percent()), h.sold()))
                .toList());

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        reportService.screeningsPerMonth().forEach(m ->
                series.getData().add(new XYChart.Data<>(m.month().toString(), m.screenings())));
        monthChart.getData().setAll(List.of(series));
    }
}
