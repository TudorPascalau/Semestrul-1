package movie.controller;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import movie.domain.Screening;
import movie.service.ScreeningService;
import movie.util.event.EntityChangeEvent;
import movie.util.observer.Observer;

import java.time.format.DateTimeFormatter;

/**
 * A cashier window: sells tickets and shows the free seats.
 * Several cashier windows are open at the same time; all of them observe the same service,
 * so a sale made in one window is seen immediately in all the others.
 */
public class CashierController implements Observer<EntityChangeEvent<Screening>> {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    @FXML private TableView<Screening> screeningTable;
    @FXML private TableColumn<Screening, String> movieColumn;
    @FXML private TableColumn<Screening, String> dateColumn;
    @FXML private TableColumn<Screening, String> hallColumn;
    @FXML private TableColumn<Screening, String> priceColumn;
    @FXML private TableColumn<Screening, String> seatsColumn;
    @FXML private Spinner<Integer> ticketsSpinner;
    @FXML private Button sellButton;
    @FXML private Label notificationLabel;

    private ScreeningService service;

    @FXML
    private void initialize() {
        // the values are computed from the screening (and its movie), so they are given as lambdas
        movieColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMovie().getTitle()));
        dateColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDateTime().format(FORMAT)));
        hallColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getHall()));
        priceColumn.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f", c.getValue().getPrice())));
        seatsColumn.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getFreeSeats() + " / " + c.getValue().getCapacity()));

        ticketsSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 10, 1));
        sellButton.disableProperty().bind(screeningTable.getSelectionModel().selectedItemProperty().isNull());
    }

    /**
     * @param service - the service shared by all the cashier windows; this window observes it
     */
    public void setService(ScreeningService service) {
        this.service = service;
        service.addObserver(this);
        loadScreenings();
    }

    /**
     * Called when the window is closed: a closed window must not be notified anymore.
     */
    public void dispose() {
        service.removeObserver(this);
    }

    @FXML
    private void onSell() {
        Screening selected = screeningTable.getSelectionModel().getSelectedItem();
        if (selected == null)
            return;
        try {
            service.sellTickets(selected.getId(), ticketsSpinner.getValue());
            // no loadScreenings() here: the service notifies all the windows (update)
        } catch (RuntimeException e) {
            Alerts.error(screeningTable, "Sale failed", e.getMessage());
        }
    }

    /**
     * Called by the service after a sale made in any cashier window.
     *
     * @param event - the screening after the sale
     */
    @Override
    public void update(EntityChangeEvent<Screening> event) {
        // the GUI may be changed only on the JavaFX thread (needed when the sale becomes asynchronous)
        Platform.runLater(() -> {
            loadScreenings();
            if(event.getData().isSoldOut()) {
                Screening s = event.getData();
                notificationLabel.setText("Sold out" + s.getMovie().getTitle() + s.getDateTime().format(FORMAT));
            }
            else {
                notificationLabel.setText("");
            }
        });
    }

    private void loadScreenings() {
        Screening selected = screeningTable.getSelectionModel().getSelectedItem();
        try {
            screeningTable.setItems(FXCollections.observableList(service.getUpcoming()));
            screeningTable.refresh();   // same ids, new free seats -> force the redraw (as in MovieController)
        } catch (RuntimeException e) {
            Alerts.error(screeningTable, "Database error", "Error while loading screenings: " + e.getMessage());
        }
        if (selected != null)
            screeningTable.getSelectionModel().select(selected);   // equals by id: the same screening stays selected
    }
}
