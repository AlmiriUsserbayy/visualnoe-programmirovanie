package kz.atu.lab13;

import java.io.IOException;
import javafx.beans.property.*;
import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Пользовательский элемент «Карточка вакансии». */
public class JobCard extends VBox {

    /** Порог, ниже которого включается псевдокласс :low-salary. */
    public static final double LOW_SALARY_THRESHOLD = 150_000;
    private static final PseudoClass LOW_SALARY = PseudoClass.getPseudoClass("low-salary");

    @FXML private Label positionLabel;
    @FXML private Label companyLabel;
    @FXML private Label salaryLabel;

    // состояние хранится в полях экземпляра, не в static
    private final StringProperty position = new SimpleStringProperty(this, "position", "");
    private final StringProperty company = new SimpleStringProperty(this, "company", "");
    private final DoubleProperty salary = new SimpleDoubleProperty(this, "salary", 0);

    private final ObjectProperty<EventHandler<ActionEvent>> onDetails = new SimpleObjectProperty<>();
    private final ObjectProperty<EventHandler<ActionEvent>> onDelete = new SimpleObjectProperty<>();

    public JobCard() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("job-card.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException ex) {
            throw new IllegalStateException("Не удалось загрузить карточку вакансии", ex);
        }
        positionLabel.textProperty().bind(position);
        companyLabel.textProperty().bind(company.concat(""));
        salaryLabel.textProperty().bind(salary.asString("Зарплата: %,.0f ₸"));

        salary.addListener((obs, o, n) -> updateSalaryPseudoClass());
        updateSalaryPseudoClass();
    }

    private void updateSalaryPseudoClass() {
        pseudoClassStateChanged(LOW_SALARY, salary.get() < LOW_SALARY_THRESHOLD);
    }

    // ---- position ----
    public void setPosition(String value) { position.set(value == null ? "" : value.trim()); }
    public String getPosition() { return position.get(); }
    public StringProperty positionProperty() { return position; }

    // ---- company ----
    public void setCompany(String value) { company.set(value == null ? "" : value.trim()); }
    public String getCompany() { return company.get(); }
    public StringProperty companyProperty() { return company; }

    // ---- salary ----
    /** @throws IllegalArgumentException если значение NaN, бесконечность или отрицательное */
    public void setSalary(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < 0) {
            throw new IllegalArgumentException(
                    "Недопустимая зарплата: " + value + ". Ожидается число >= 0.");
        }
        salary.set(value);
    }
    public double getSalary() { return salary.get(); }
    public DoubleProperty salaryProperty() { return salary; }

    // ---- события ----
    public void setOnDetails(EventHandler<ActionEvent> handler) { onDetails.set(handler); }
    public ObjectProperty<EventHandler<ActionEvent>> onDetailsProperty() { return onDetails; }

    public void setOnDelete(EventHandler<ActionEvent> handler) { onDelete.set(handler); }
    public ObjectProperty<EventHandler<ActionEvent>> onDeleteProperty() { return onDelete; }

    @FXML private void handleDetails(ActionEvent event) {
        EventHandler<ActionEvent> h = onDetails.get();
        if (h != null) h.handle(event);
    }

    // карточка сама себя не удаляет — только сообщает наружу
    @FXML private void handleDelete(ActionEvent event) {
        EventHandler<ActionEvent> h = onDelete.get();
        if (h != null) h.handle(event);
    }
}
