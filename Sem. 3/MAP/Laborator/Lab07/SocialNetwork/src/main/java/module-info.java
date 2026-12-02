module socialnetwork {
    requires java.sql;
    requires org.postgresql.jdbc;
    requires javafx.controls;
    requires javafx.fxml;

    exports application to javafx.graphics;
    opens ui to javafx.fxml;
    opens domain to javafx.base;
}
