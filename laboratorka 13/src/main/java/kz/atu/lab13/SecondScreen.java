package kz.atu.lab13;

import javafx.scene.Scene;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Второй экран: тот же JobCard, тот же FXML и CSS. */
public class SecondScreen {
    public static void show() {
        JobCard card = new JobCard();
        card.setPosition("QA Engineer");
        card.setCompany("Kaspi.kz");
        card.setSalary(450_000);
        card.setOnDetails(e -> System.out.println("Второй экран: " + card.getPosition()));
        card.setOnDelete(e -> ((VBox) card.getParent()).getChildren().remove(card));

        VBox root = new VBox(12, card);
        root.setStyle("-fx-padding: 16;");
        Scene scene = new Scene(root, 420, 220);
        scene.getStylesheets().add(SecondScreen.class.getResource("styles.css").toExternalForm());

        Stage stage = new Stage();
        stage.setTitle("Второй экран");
        stage.setScene(scene);
        stage.show();
    }
}
