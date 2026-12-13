package ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.stage.Window;
import repository.RepositoryException;
import service.ReportService;
import service.ReportService.HistoryEntry;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/** Displays the activity history of the authenticated user. */
public final class ReportController {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    @FXML private DatePicker fromDate;
    @FXML private DatePicker toDate;
    @FXML private ListView<HistoryEntry> historyList;

    @FXML private Spinner<Integer> topLimit;
    @FXML private ListView<String> topUsersList;

    private ReportService reportService;
    private long userId;

    /**
     * Opens the report window for the authenticated user.
     * @param owner the authenticated user's main window
     * @param reportService the service that generates reports
     * @param userId ID of the authenticated user
     * @throws IOException if the report view cannot be loaded
     */
    public static void show(Window owner, ReportService reportService, long userId)
            throws IOException {
        FXMLLoader loader = new FXMLLoader(
                ReportController.class.getResource("/ui/report-view.fxml"));

        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.setTitle("Reports");
        stage.setScene(new Scene(loader.load()));

        ReportController controller = loader.getController();
        controller.reportService = reportService;
        controller.userId = userId;

        stage.show();
    }

    /** Configures how each history row is displayed. */
    @FXML
    private void initialize() {
        historyList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(HistoryEntry entry, boolean empty) {
                super.updateItem(entry, empty);
                setText(empty || entry == null ? null : formatEntry(entry));
            }
        });

        toDate.setValue(LocalDate.now());
        fromDate.setValue(LocalDate.now());

        topLimit.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, Integer.MAX_VALUE, 10));
    }

    /** Validates the selected dates and generates the report. */
    @FXML
    private void onGenerate() {
        LocalDate from = fromDate.getValue();
        LocalDate to = toDate.getValue();
        Window owner = historyList.getScene().getWindow();

        historyList.getItems().clear();

        if (from == null || to == null) {
            MessageAlert.error(owner, "Invalid date range", "Select both dates.");
            return;
        }
        if (from.isAfter(to)) {
            MessageAlert.error(owner, "Invalid date range",
                    "The start date must be on or before the end date.");
            return;
        }

        try {
            List<HistoryEntry> entries = reportService.getHistory(userId, from, to);
            if (entries.isEmpty()) {
                MessageAlert.info(owner, "Activity history",
                        "No activity was found in the selected period.");
                return;
            }

            historyList.getItems().setAll(entries);
        }
        catch (RepositoryException e) {
            MessageAlert.error(owner, "Could not generate the report", e.getMessage());
        }
    }

    /** Formats a history entry for the list. */
    private String formatEntry(HistoryEntry entry) {
        String activity = switch (entry.type()) {
            case FRIENDSHIP_CREATED -> "Became friends with user #";
            case REQUEST_SENT -> "Sent a request to user #";
            case REQUEST_RECEIVED -> "Received a request from user #";
        };

        String status = entry.status() == null ? "" : " (" + entry.status() + ")";
        return entry.date().format(DATE_FORMAT) + " | "
                + activity + entry.otherUserId() + status;
    }

    /** Generates the ranking for the selected number of users. */
    @FXML
    private void onGenerateTopUsers() {
        Window owner = topUsersList.getScene().getWindow();
        topUsersList.getItems().clear();

        try {
            List<ReportService.UserStat> ranking = reportService.getTopUsers(topLimit.getValue());
            if (ranking.isEmpty()) {
                MessageAlert.info(owner, "Top users", "There are no users to display.");
                return;
            }

            topUsersList.getItems().setAll(ranking.stream()
                    .map(row -> "%s %s (#%d) | Friends: %d".formatted(
                            row.firstName(), row.lastName(), row.userId(), row.friendCount()))
                    .collect(Collectors.toList()));
        }
        catch (RepositoryException e) {
            MessageAlert.error(owner, "Could not generate the ranking", e.getMessage());
        }
    }
}
