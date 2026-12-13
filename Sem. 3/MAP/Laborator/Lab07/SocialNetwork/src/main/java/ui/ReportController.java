package ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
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

    @FXML private ListView<String> friendSuggestionList;

    @FXML private PieChart requestStatusChart;
    @FXML private BarChart<String, Number> monthlyFriendshipsChart;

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

    /** Generates friendship suggestions for the selected user */
    @FXML
    private void onGenerateFriendSuggestions() {
        Window owner = friendSuggestionList.getScene().getWindow();
        friendSuggestionList.getItems().clear();

        try {
            List<ReportService.FriendSuggestion> suggestions = reportService.getFriendSuggestions(userId);

            if(suggestions.isEmpty()) {
                MessageAlert.info(owner, "Friend suggestions", "There are no friends to display.");
                return;
            }

            friendSuggestionList.getItems().setAll(suggestions.stream()
                .map(row -> "%s %s (%d) | Mutual friends(#%d)".formatted(
                        row.firstName(), row.lastName(), row.userId(), row.mutualFriendCount()))
                .collect(Collectors.toList()));
        }
        catch (RepositoryException | IllegalArgumentException e) {
            MessageAlert.error(owner, "Could not generate the ranking", e.getMessage());
        }
    }

    /** Generates and displays statistics for the authenticated user. */
    @FXML
    private void onGenerateStatistics() {
        Window owner = historyList.getScene().getWindow();
        requestStatusChart.getData().clear();
        monthlyFriendshipsChart.getData().clear();

        try {
            ReportService.Statistics statistics = reportService.getStatistics(userId);

            boolean hasRequests = statistics.requestsByStatus().stream().anyMatch(row -> row.count() > 0);

            if (!hasRequests && statistics.friendshipsByMonth().isEmpty()) {
                MessageAlert.info(owner, "Statistics",
                        "There are no friend requests or friendships to display.");
                return;
            }

            if (hasRequests) {
                requestStatusChart.getData().setAll(statistics.requestsByStatus().stream()
                        .map(row -> new PieChart.Data(
                                "%s (%d)".formatted(row.status(), row.count()), row.count()))
                        .collect(Collectors.toList()));
            }

            if (!statistics.friendshipsByMonth().isEmpty()) {
                XYChart.Series<String, Number> series = new XYChart.Series<>();
                series.getData().setAll(statistics.friendshipsByMonth().stream()
                        .map(row -> new XYChart.Data<String, Number>(
                                row.month().toString(), row.count()))
                        .collect(Collectors.toList()));

                monthlyFriendshipsChart.getData().add(series);
            }
        }
        catch (RepositoryException e) {
            MessageAlert.error(owner, "Could not generate the statistics", e.getMessage());
        }
    }
}
