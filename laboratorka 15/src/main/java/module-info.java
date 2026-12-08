module com.example.lab15 {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.example.lab15.controller to javafx.fxml;
    opens com.example.lab15.model to javafx.base;
    exports com.example.lab15;
}
