package kz.atu.lab13;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MainApp extends Application {

    private final VBox list = new VBox(12);

    @Override
    public void start(Stage stage) {
        addCard("Java Developer", "Kaspi.kz", 700_000);
        addCard("Frontend Developer", "Chocofamily", 550_000);
        addCard("Стажёр-аналитик", "Beeline Kazakhstan", 120_000); // сработает :low-salary

        Button addBtn = new Button("Добавить вакансию");
        addBtn.setOnAction(e -> addCard("DevOps Engineer", "Halyk Bank", 600_000));

        Button badBtn = new Button("Проверить ошибку (зарплата -5)");
        badBtn.setOnAction(e -> {
            try {
                new JobCard().setSalary(-5);
            } catch (IllegalArgumentException ex) {
                new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait();
            }
        });

        Button secondBtn = new Button("Второй экран");
        secondBtn.setOnAction(e -> SecondScreen.show());

        HBox toolbar = new HBox(8, addBtn, badBtn, secondBtn);
        toolbar.setStyle("-fx-padding: 8;");

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        VBox root = new VBox(toolbar, scroll);

        Scene scene = new Scene(root, 620, 520);
        scene.getStylesheets().add(getClass().getResource("styles.css").toExternalForm());
        stage.setTitle("Каталог вакансий");
        stage.setScene(scene);
        stage.show();
    }

    private void addCard(String position, String company, double salary) {
        JobCard card = new JobCard();
        card.setPosition(position);
        card.setCompany(company);
        card.setSalary(salary);

        // данные берутся из самой карточки, а не из «чужих» переменных
        card.setOnDetails(e -> new Alert(Alert.AlertType.INFORMATION,
                card.getPosition() + " / " + card.getCompany()
                        + " / " + String.format("%,.0f ₸", card.getSalary())).showAndWait());

        // удаление выполняет внешний код
        card.setOnDelete(e -> list.getChildren().remove(card));

        list.getChildren().add(card);
    }

    public static void main(String[] args) { launch(args); }
}
