package com.example.lab15.controller;

import com.example.lab15.model.Book;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import java.util.List;

public class StatsController {
    @FXML private Label totalLabel;
    @FXML private Label availableLabel;
    @FXML private Label issuedLabel;

    public void setStats(List<Book> books) {
        long total = books.size();
        long available = books.stream().filter(Book::isAvailable).count();
        long issued = total - available;

        totalLabel.setText("Всего книг в фонде: " + total);
        availableLabel.setText("Доступно для выдачи: " + available);
        issuedLabel.setText("Выдано читателям: " + issued);
    }

    @FXML
    private void onCloseClick() {
        Stage stage = (Stage) totalLabel.getScene().getWindow();
        stage.close();
    }
}
