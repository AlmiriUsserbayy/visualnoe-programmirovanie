package com.example.lab15.controller;

import com.example.lab15.MainApp;
import com.example.lab15.model.Book;
import com.example.lab15.repository.BookRepository;
import com.example.lab15.service.BookService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;

public class MainController {
    @FXML private TextField searchField;
    @FXML private ComboBox<String> genreFilterBox;
    @FXML private TableView<Book> bookTable;
    @FXML private TableColumn<Book, String> titleCol;
    @FXML private TableColumn<Book, String> authorCol;
    @FXML private TableColumn<Book, Integer> yearCol;
    @FXML private TableColumn<Book, String> genreCol;
    @FXML private TableColumn<Book, String> statusCol;

    @FXML private TextField titleField;
    @FXML private TextField authorField;
    @FXML private TextField yearField;
    @FXML private TextField genreField;
    @FXML private CheckBox availableCheckBox;
    @FXML private Label statusLabel;

    private final BookService bookService = new BookService(new BookRepository());
    private final ObservableList<Book> tableData = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        titleCol.setCellValueFactory(new PropertyValueFactory<>("title"));
        authorCol.setCellValueFactory(new PropertyValueFactory<>("author"));
        yearCol.setCellValueFactory(new PropertyValueFactory<>("year"));
        genreCol.setCellValueFactory(new PropertyValueFactory<>("genre"));
        statusCol.setCellValueFactory(new PropertyValueFactory<>("statusText"));

        bookTable.setItems(tableData);
        updateGenreFilter();
        refreshTable();

        bookTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                titleField.setText(newSel.getTitle());
                authorField.setText(newSel.getAuthor());
                yearField.setText(String.valueOf(newSel.getYear()));
                genreField.setText(newSel.getGenre());
                availableCheckBox.setSelected(newSel.isAvailable());
            }
        });

        searchField.textProperty().addListener((obs, oldVal, newVal) -> refreshTable());
        genreFilterBox.valueProperty().addListener((obs, oldVal, newVal) -> refreshTable());
    }

    @FXML
    private void onAddClick() {
        try {
            bookService.addBook(titleField.getText(), authorField.getText(), yearField.getText(), genreField.getText(), availableCheckBox.isSelected());
            clearForm();
            updateGenreFilter();
            refreshTable();
            statusLabel.setText("Книга успешно добавлена.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void onUpdateClick() {
        Book selected = bookTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Выберите книгу в таблице для изменения.");
            return;
        }
        try {
            bookService.updateBook(selected, titleField.getText(), authorField.getText(), yearField.getText(), genreField.getText(), availableCheckBox.isSelected());
            updateGenreFilter();
            refreshTable();
            bookTable.refresh();
            statusLabel.setText("Запись обновлена.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void onDeleteClick() {
        Book selected = bookTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Выберите книгу для удаления.");
            return;
        }
        bookService.deleteBook(selected);
        clearForm();
        updateGenreFilter();
        refreshTable();
        statusLabel.setText("Книга удалена.");
    }

    @FXML
    private void onClearClick() {
        clearForm();
        bookTable.getSelectionModel().clearSelection();
    }

    @FXML
    private void onOpenStatsClick() {
        try {
            FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("stats-view.fxml"));
            Parent root = loader.load();
            StatsController controller = loader.getController();
            controller.setStats(bookService.getAllBooks());

            Stage stage = new Stage();
            stage.setTitle("Статистика библиотеки");
            stage.initModality(Modality.APPLICATION_MODAL);
            Scene scene = new Scene(root);
            scene.getStylesheets().add(MainApp.class.getResource("style.css").toExternalForm());
            stage.setScene(scene);
            stage.showAndWait();
        } catch (IOException e) {
            showError("Не удалось открыть окно статистики: " + e.getMessage());
        }
    }


    private void refreshTable() {
        tableData.setAll(bookService.filterBooks(searchField.getText(), genreFilterBox.getValue()));
    }

    private void updateGenreFilter() {
        String current = genreFilterBox.getValue();
        ObservableList<String> genres = FXCollections.observableArrayList("Все жанры");
        bookService.getAllBooks().stream()
                .map(Book::getGenre)
                .distinct()
                .forEach(genres::add);
        genreFilterBox.setItems(genres);
        genreFilterBox.setValue(genres.contains(current) ? current : "Все жанры");
    }

    private void clearForm() {
        titleField.clear();
        authorField.clear();
        yearField.clear();
        genreField.clear();
        availableCheckBox.setSelected(true);
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Ошибка ввода");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
