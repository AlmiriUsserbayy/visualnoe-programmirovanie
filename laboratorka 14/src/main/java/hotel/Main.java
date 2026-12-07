package hotel;

import javafx.animation.*;
import javafx.application.Application;
import javafx.geometry.*;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.scene.text.*;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Scale;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.*;

/** Ресепшн отеля: ключи, цены, ремонт, бронь по телефону и открытие двери перетаскиванием. */
public class Main extends Application {

    private static final String[] TYPES = {"стандартный", "двухспальный", "люкс", "президентский"};
    private static final int[] PRICES = {8000, 12000, 20000, 40000}; // тенге за ночь
    private static final int[] ROOMS = {101, 102, 103, 201, 202, 203, 301, 302, 303, 401, 402, 403};
    private static final Set<Integer> START_BUSY = Set.of(102, 202, 303, 401);
    private static final String[] PROBLEMS = {"сломан душ", "не работает кондиционер", "течёт кран",
            "не закрывается окно", "перегорел свет", "сломан замок на балконе"};
    private static final String WELCOME = "Добро пожаловать! Наведите на ключ — расскажу про номер.";
    private static final String BG = "-fx-background-color: linear-gradient(to bottom, #17323a, #10242b);";

    // размеры фона (bg.png): ширина 586, сверху добавлено 150 px, верх стойки на y = 345
    private static final double STAGE_W = 520, DESK_Y = 345, ADMIN_X = 150;

    private final Set<Integer> busy = new HashSet<>(START_BUSY);
    private final Set<Integer> booked = new HashSet<>();
    private final Map<Integer, String> repair = new HashMap<>();
    private final Random rnd = new Random();
    private boolean repairMode;

    private Scene scene;
    private Image headImg, bodyImg, bgImg;

    // ресепшн
    private Label say;
    private Polygon tail;
    private ImageView head;
    private RotateTransition slow, fast;
    private VBox board;
    private boolean choosing;

    // коридор
    private Integer current;
    private Label status;
    private final List<Door> doors = new ArrayList<>();

    private static String typeOf(int n) { return TYPES[n / 100 - 1]; }

    private static String price(int n) {
        int p = PRICES[n / 100 - 1];
        return String.format("%d %03d тг", p / 1000, p % 1000);
    }

    @Override
    public void start(Stage stage) {
        headImg = new Image(getClass().getResourceAsStream("/head.png"));
        bodyImg = new Image(getClass().getResourceAsStream("/body.png"));
        bgImg = new Image(getClass().getResourceAsStream("/bg.png"));
        scene = new Scene(buildReception(), 1120, 800);
        stage.setTitle("Отель «Шестерёнка»");
        stage.setScene(scene);
        stage.show();
    }

    // ---------------------------------------------------------------- ресепшн

    private Parent buildReception() {
        choosing = false;
        double s = STAGE_W / bgImg.getWidth();
        double stageH = bgImg.getHeight() * s;

        ImageView bgView = new ImageView(bgImg);
        bgView.setFitWidth(STAGE_W);
        bgView.setPreserveRatio(true);

        // передняя часть стойки поверх администратора: он стоит за ней
        ImageView front = new ImageView(bgImg);
        front.setViewport(new Rectangle2D(0, DESK_Y, bgImg.getWidth(), bgImg.getHeight() - DESK_Y));
        front.setFitWidth(STAGE_W);
        front.setPreserveRatio(true);
        front.setLayoutY(DESK_Y * s);

        head = new ImageView(headImg);
        head.setPreserveRatio(true);
        head.setFitWidth(70);
        ImageView body = new ImageView(bodyImg);
        body.setPreserveRatio(true);
        body.setFitWidth(160);
        body.setViewOrder(-1);
        slow = spinner(3);
        fast = spinner(0.6);
        VBox admin = new VBox(-12, head, body);
        admin.setAlignment(Pos.TOP_CENTER);
        double adminH = 70 + body.getFitWidth() * bodyImg.getHeight() / bodyImg.getWidth() - 12;
        double adminTop = DESK_Y * s - adminH + 12;
        admin.setLayoutX(ADMIN_X * s - 80);
        admin.setLayoutY(adminTop);

        tail = new Polygon(0, 0, 24, 0, 12, 14);
        say = new Label(WELCOME);
        say.setWrapText(true);
        say.setPrefWidth(240);
        say.setMinHeight(52);
        say.setPadding(new Insets(10, 14, 10, 14));
        setBubble(false);
        VBox bubbleBox = new VBox(0, say, tail);
        bubbleBox.setAlignment(Pos.TOP_CENTER);
        bubbleBox.setMouseTransparent(true);
        bubbleBox.setLayoutX(ADMIN_X * s - 120);
        bubbleBox.layoutYProperty().bind(bubbleBox.heightProperty().negate().add(adminTop - 2));

        Button phone = new Button();
        phone.setGraphic(phoneIcon());
        phone.setStyle("-fx-background-color: transparent; -fx-padding: 2;");
        phone.setCursor(Cursor.HAND);
        phone.setAccessibleText("Телефон: позвонить и забронировать номер");
        phone.setTooltip(new Tooltip("Позвонить и забронировать номер"));
        phone.setOnAction(e -> openPhone());
        phone.setLayoutX(410 * s);
        phone.setLayoutY(DESK_Y * s - 50);

        Pane stagePane = new Pane(bgView, admin, front, phone, bubbleBox);
        stagePane.setPrefSize(STAGE_W, stageH);
        stagePane.setMinSize(STAGE_W, stageH);
        stagePane.setMaxSize(STAGE_W, stageH);

        board = new VBox(6);
        board.setPadding(new Insets(14));
        board.setStyle("-fx-background-color: #5b3a25; -fx-border-color: #3e2617; -fx-border-width: 6;"
                + "-fx-border-radius: 10; -fx-background-radius: 10;");
        refreshBoard();

        ToggleButton repairBtn = new ToggleButton("Ремонт номера");
        repairBtn.setSelected(repairMode);
        repairBtn.setOnAction(e -> {
            repairMode = repairBtn.isSelected();
            tell(repairMode ? "Режим ремонта: нажмите на ключ — отправлю номер в ремонт, на сломанный — починим."
                            : "Режим ремонта выключен.", false);
        });
        Button reset = new Button("Сбросить все ключи");
        reset.setOnAction(e -> {
            busy.clear(); // сбрасываются все номера, в том числе занятые
            booked.clear();
            repair.clear();
            repairMode = false;
            repairBtn.setSelected(false);
            refreshBoard();
            tellLater("Все номера свободны: ключи вернулись на доску, брони и ремонт сняты.", false);
        });
        Button occupied = new Button("Занятые номера");
        occupied.setOnAction(e -> showOccupied());
        Button free = new Button("Освободить комнату");
        free.setOnAction(e -> freeRoom());
        VBox controls = new VBox(8, new HBox(10, occupied, free), new HBox(10, repairBtn, reset));

        VBox right = new VBox(12, board, controls);
        right.setAlignment(Pos.TOP_LEFT);

        Label title = new Label("Отель «Шестерёнка»: ресепшн");
        title.setTextFill(Color.web("#f3ecd9"));
        title.setFont(Font.font("Serif", FontWeight.EXTRA_BOLD, 28));
        Label hint = new Label("Наведите на ключ, нажмите на него — и идите к дверям. Телефон на стойке: бронь номера.");
        hint.setTextFill(Color.web("#f3ecd9aa"));

        HBox lobby = new HBox(24, stagePane, right);
        lobby.setAlignment(Pos.TOP_LEFT);
        VBox root = new VBox(10, title, hint, lobby);
        root.setPadding(new Insets(20));
        root.setStyle(BG);
        return root;
    }

    private void refreshBoard() {
        board.getChildren().clear();
        for (int floor = 1; floor <= 4; floor++) {
            Label rowName = new Label(TYPES[floor - 1] + "\n" + String.format("%d %03d тг", PRICES[floor - 1] / 1000, PRICES[floor - 1] % 1000));
            rowName.setTextFill(Color.web("#f3ecd9"));
            rowName.setFont(Font.font("Serif", FontWeight.BOLD, 14));
            rowName.setPrefWidth(110);
            HBox row = new HBox(8, rowName);
            row.setAlignment(Pos.CENTER_LEFT);
            for (int n : ROOMS) if (n / 100 == floor) row.getChildren().add(makeSlot(n));
            board.getChildren().add(row);
        }
    }

    private static String list(Collection<Integer> rooms, Map<Integer, String> notes) {
        if (rooms.isEmpty()) return "нет";
        StringBuilder sb = new StringBuilder();
        for (int n : new TreeSet<>(rooms)) {
            sb.append("\n  ").append(n).append(" — ").append(typeOf(n));
            if (notes != null) sb.append(", ").append(notes.get(n));
        }
        return sb.toString();
    }

    private void showOccupied() {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.initOwner(scene.getWindow());
        a.setTitle("Занятые номера");
        a.setHeaderText("Занятые номера");
        a.setContentText("Заняты гостями: " + list(busy, null)
                + "\n\nЗабронированы: " + list(booked, null)
                + "\n\nНа ремонте: " + list(repair.keySet(), repair));
        a.showAndWait();
    }

    private void freeRoom() {
        List<Integer> items = new ArrayList<>(new TreeSet<>(busy));
        for (int n : new TreeSet<>(booked)) if (!items.contains(n)) items.add(n);
        if (items.isEmpty()) {
            tell("Занятых и забронированных номеров нет — освобождать нечего.", false);
            return;
        }
        ChoiceDialog<Integer> dlg = new ChoiceDialog<>(items.get(0), items);
        dlg.initOwner(scene.getWindow());
        dlg.setTitle("Освободить комнату");
        dlg.setHeaderText("Какой номер освободить?\n(занятый гостем или с бронью)");
        dlg.setContentText("Номер:");
        dlg.showAndWait().ifPresent(n -> {
            busy.remove(n);
            booked.remove(n);
            refreshBoard();
            tellLater("Номер " + n + " освобождён: гость выехал, ключ вернулся на доску.", false);
        });
    }

    private boolean isFree(int n) { return !busy.contains(n) && !booked.contains(n) && !repair.containsKey(n); }

    private String describe(int n) {
        if (busy.contains(n)) return "Номер " + n + " к сожалению занят.";
        if (repair.containsKey(n)) return "Номер " + n + " на ремонте: " + repair.get(n) + ". Ключ выдать не могу.";
        if (booked.contains(n)) return "Номер " + n + " забронирован по телефону, ключ ждёт гостя.";
        return "Номер " + n + " — " + typeOf(n) + ", " + price(n) + " за ночь.";
    }

    private Button makeSlot(int n) {
        Button b = new Button();
        b.setPrefSize(92, 122);
        String base = "-fx-background-color: transparent; -fx-background-radius: 8; -fx-padding: 4;";
        if (busy.contains(n)) {
            b.setText(String.valueOf(n));
            b.setTextFill(Color.web("#ffffff88"));
            b.setFont(Font.font("Serif", 18));
            b.setStyle(base + "-fx-border-color: #ffffff55; -fx-border-width: 2; -fx-border-radius: 8;"
                    + "-fx-border-style: segments(6, 6);");
        } else if (repair.containsKey(n)) {
            b.setGraphic(makeKey(n, true));
            b.setStyle(base);
        } else if (booked.contains(n)) {
            Group k = makeKey(n, false);
            k.setScaleX(0.8);
            k.setScaleY(0.8);
            Label stamp = new Label("БРОНЬ");
            stamp.setStyle("-fx-text-fill: #ff8a7a; -fx-font-weight: bold; -fx-font-size: 13;"
                    + "-fx-border-color: #ff8a7a; -fx-border-width: 2; -fx-border-radius: 4; -fx-padding: 0 3 0 3;"
                    + "-fx-background-color: #3e2617;");
            stamp.setRotate(-18);
            StackPane sp = new StackPane(new Group(k), stamp);
            StackPane.setAlignment(stamp, Pos.CENTER_RIGHT);
            b.setGraphic(sp);
            b.setStyle(base);
        } else {
            b.setGraphic(makeKey(n, false));
            b.setStyle(base);
        }
        b.setAccessibleText(describe(n));
        b.setCursor(isFree(n) ? Cursor.HAND : Cursor.DEFAULT);
        b.hoverProperty().addListener((o, was, now) -> onSlotFocus(b, n, now || b.isFocused()));
        b.focusedProperty().addListener((o, was, now) -> onSlotFocus(b, n, now || b.isHover()));
        b.setOnAction(e -> onSlotClick(n));
        return b;
    }

    private void onSlotFocus(Button b, int n, boolean active) {
        if (choosing) return;
        boolean free = isFree(n);
        String on = free ? "#ffffff18" : "#e0705f33";
        if (active) {
            startSpin(slow);
            tell(describe(n), !free);
            b.setStyle(b.getStyle().replace("transparent", on));
        } else {
            stopSpin();
            tell("Выберите ключ — отдам, и пойдём к дверям.", false);
            b.setStyle(b.getStyle().replace(on, "transparent"));
        }
    }

    private void onSlotClick(int n) {
        if (repairMode) {
            String msg;
            boolean bad = false;
            if (busy.contains(n)) { msg = "В номере " + n + " живут гости, в ремонт его не отправить."; bad = true; }
            else if (booked.contains(n)) { msg = "Номер " + n + " забронирован, в ремонт не отправляю."; bad = true; }
            else if (repair.containsKey(n)) { repair.remove(n); msg = "Мастер всё починил: номер " + n + " снова свободен."; }
            else {
                String p = PROBLEMS[rnd.nextInt(PROBLEMS.length)];
                repair.put(n, p);
                msg = "В номере " + n + " " + p + "! Ключ сломан, отправляю на ремонт.";
                bad = true;
            }
            refreshBoard();
            tellLater(msg, bad);
        } else if (isFree(n)) {
            pick(n);
        } else {
            tell(describe(n), true);
        }
    }

    private void pick(int n) {
        current = n;
        choosing = true;
        tell("Отличный выбор, номер " + n + "! Идёмте к дверям.", false);
        startSpin(fast);
        PauseTransition wait = new PauseTransition(Duration.seconds(1.3));
        wait.setOnFinished(e -> {
            stopSpin();
            scene.setRoot(buildHall());
        });
        wait.play();
    }

    private void tell(String text, boolean bad) {
        setBubble(bad);
        say.setText(text);
    }

    private void tellLater(String text, boolean bad) { // после перерисовки доски hover может перебить текст
        PauseTransition p = new PauseTransition(Duration.millis(80));
        p.setOnFinished(e -> tell(text, bad));
        p.play();
    }

    private void setBubble(boolean bad) {
        String c = bad ? "#f4cfc8" : "#f3ecd9";
        tail.setFill(Color.web(c));
        say.setStyle("-fx-background-color: " + c + "; -fx-background-radius: 14; -fx-text-fill: #1b1b1b; -fx-font-size: 15;");
    }

    private RotateTransition spinner(double seconds) {
        RotateTransition rt = new RotateTransition(Duration.seconds(seconds), head);
        rt.setByAngle(360);
        rt.setCycleCount(Animation.INDEFINITE);
        rt.setInterpolator(Interpolator.LINEAR);
        return rt;
    }

    private void startSpin(RotateTransition t) {
        slow.stop();
        fast.stop();
        t.play();
    }

    private void stopSpin() {
        slow.stop();
        fast.stop();
        head.setRotate(0);
    }

    // ---------------------------------------------------------------- телефон

    private Group phoneIcon() {
        Color gold = Color.web("#d4a84b");
        Rectangle bodyR = new Rectangle(0, 14, 64, 32);
        bodyR.setArcWidth(14);
        bodyR.setArcHeight(14);
        bodyR.setFill(Color.web("#1f1f22"));
        bodyR.setStroke(gold);
        bodyR.setStrokeWidth(2);
        Circle dial = new Circle(32, 31, 11, gold);
        Circle hub = new Circle(32, 31, 4, Color.web("#1f1f22"));
        Rectangle handset = new Rectangle(4, 2, 56, 9);
        handset.setArcWidth(9);
        handset.setArcHeight(9);
        handset.setFill(Color.web("#2b2b2f"));
        handset.setStroke(gold);
        Circle e1 = new Circle(8, 8, 6, Color.web("#2b2b2f"));
        Circle e2 = new Circle(56, 8, 6, Color.web("#2b2b2f"));
        e1.setStroke(gold);
        e2.setStroke(gold);
        return new Group(bodyR, dial, hub, handset, e1, e2);
    }

    private String shown(StringBuilder d) {
        StringBuilder sb = new StringBuilder("Номер комнаты:  ");
        for (int i = 0; i < 3; i++) sb.append(i < d.length() ? d.charAt(i) : '_').append(' ');
        return sb.toString();
    }

    private void openPhone() {
        final double R = 92;
        Stage st = new Stage();
        st.initOwner(scene.getWindow());
        st.initModality(Modality.APPLICATION_MODAL);
        st.setTitle("Телефон: бронь номера");

        StringBuilder dialed = new StringBuilder();
        Label display = new Label(shown(dialed));
        display.setTextFill(Color.web("#f3ecd9"));
        display.setFont(Font.font("Monospaced", FontWeight.BOLD, 20));
        Label info = new Label("Нажмите на отверстие с цифрой, диск прокрутится.\nНаберите 3 цифры номера комнаты.");
        info.setTextFill(Color.web("#f3ecd9aa"));

        Circle plate = new Circle(R + 40, Color.web("#d9d4c4"));
        plate.setStroke(Color.web("#d4a84b"));
        plate.setStrokeWidth(4);
        Group digits = new Group();
        Group dialGroup = new Group();
        Shape disc = new Circle(R + 30);
        List<Circle> hits = new ArrayList<>();
        boolean[] spinning = {false};

        for (int k = 1; k <= 10; k++) {
            final int digit = k % 10;
            final double th = 40 - 28 * (k - 1);
            double rad = Math.toRadians(th);
            double x = R * Math.sin(rad), y = -R * Math.cos(rad);
            Text t = new Text(String.valueOf(digit));
            t.setFont(Font.font("Serif", FontWeight.BOLD, 18));
            t.setFill(Color.web("#2a1d08"));
            t.setX(x - t.getLayoutBounds().getWidth() / 2);
            t.setY(y + 6);
            digits.getChildren().add(t);
            disc = Shape.subtract(disc, new Circle(x, y, 17));

            Circle hit = new Circle(x, y, 17, Color.TRANSPARENT);
            hit.setCursor(Cursor.HAND);
            final double delta = 60 - th; // насколько довернуть диск до упора
            hit.setOnMouseClicked(ev -> {
                if (spinning[0] || dialed.length() >= 3) return;
                spinning[0] = true;
                double ms = 300 + delta * 2.2;
                Timeline out = new Timeline(new KeyFrame(Duration.millis(ms),
                        new KeyValue(dialGroup.rotateProperty(), delta, Interpolator.EASE_OUT)));
                out.setOnFinished(x1 -> {
                    dialed.append(digit);
                    display.setText(shown(dialed));
                    Timeline back = new Timeline(new KeyFrame(Duration.millis(ms),
                            new KeyValue(dialGroup.rotateProperty(), 0, Interpolator.EASE_BOTH)));
                    back.setOnFinished(x2 -> {
                        spinning[0] = false;
                        if (dialed.length() == 3) {
                            st.close();
                            onDial(Integer.parseInt(dialed.toString()));
                        }
                    });
                    back.play();
                });
                out.play();
            });
            hits.add(hit);
        }
        disc.setFill(Color.web("#2c2c30", 0.95));
        Circle center = new Circle(36, Color.web("#d4a84b"));
        dialGroup.getChildren().addAll(disc, center);
        dialGroup.getChildren().addAll(hits);

        Rectangle stopper = new Rectangle(-4, -(R + 46), 8, 28);
        stopper.setFill(Color.web("#888888"));
        stopper.setStroke(Color.web("#444444"));
        stopper.getTransforms().add(new Rotate(60));

        Group dial = new Group(plate, digits, dialGroup, stopper);
        Button clear = new Button("Стереть");
        clear.setOnAction(e -> { if (!spinning[0]) { dialed.setLength(0); display.setText(shown(dialed)); } });
        Button hangUp = new Button("Положить трубку");
        hangUp.setOnAction(e -> st.close());

        VBox root = new VBox(12, display, info, dial, new HBox(10, clear, hangUp));
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(16));
        root.setStyle(BG);
        st.setScene(new Scene(root, 360, 520));
        st.show();
    }

    private void onDial(int n) {
        boolean exists = Arrays.stream(ROOMS).anyMatch(r -> r == n);
        if (!exists) tellLater("Алло! Номера " + n + " в нашем отеле нет.", true);
        else if (busy.contains(n)) tellLater("Алло! Номер " + n + " к сожалению занят.", true);
        else if (repair.containsKey(n)) tellLater("Алло! В номере " + n + " " + repair.get(n) + ", он на ремонте.", true);
        else if (booked.contains(n)) tellLater("Алло! Номер " + n + " уже забронирован.", true);
        else {
            booked.add(n);
            refreshBoard();
            tellLater("Алло, отель! Бронирую номер " + n + " — " + typeOf(n) + ", " + price(n)
                    + " за ночь. Ключ ждёт вас.", false);
        }
    }

    // ---------------------------------------------------------------- коридор

    private static class Door {
        final int n;
        final StackPane node = new StackPane();
        final Scale scale = new Scale(1, 1, 0, 0); // створка поворачивается вокруг левого края
        boolean open;
        Door(int n) { this.n = n; }
    }

    private Parent buildHall() {
        doors.clear();
        Label title = new Label("Коридор");
        title.setTextFill(Color.web("#f3ecd9"));
        title.setFont(Font.font("Serif", FontWeight.EXTRA_BOLD, 28));
        Button back = new Button("Вернуться на ресепшн");
        back.setOnAction(e -> {
            current = null;
            scene.setRoot(buildReception());
        });
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox top = new HBox(12, title, gap, back);
        top.setAlignment(Pos.CENTER_LEFT);

        status = new Label();
        status.setMaxWidth(Double.MAX_VALUE);
        status.setPadding(new Insets(10, 14, 10, 14));
        say("Перетащите ключ " + current + " (" + typeOf(current) + ", " + price(current)
                + " за ночь) на нужную дверь.", null);

        TilePane grid = new TilePane(18, 24);
        grid.setPrefColumns(6);
        grid.setAlignment(Pos.TOP_CENTER);
        for (int n : ROOMS) {
            Door d = buildDoor(n);
            doors.add(d);
            grid.getChildren().add(d.node);
        }

        VBox content = new VBox(14, top, status, grid);
        content.setPadding(new Insets(22));
        content.setStyle(BG);

        StackPane root = new StackPane(content);
        if (current != null) root.getChildren().add(buildHeldKey());
        return root;
    }

    private Door buildDoor(int n) {
        Door d = new Door(n);
        d.node.setPrefSize(110, 165);
        d.node.setMaxSize(110, 165);

        Rectangle roomBg = new Rectangle(110, 165, Color.web("#e8b95a"));
        roomBg.setArcWidth(10);
        roomBg.setArcHeight(10);
        Label roomText = new Label(typeOf(n) + "\n" + price(n));
        roomText.setTextFill(Color.web("#3a2210"));
        roomText.setTextAlignment(TextAlignment.CENTER);
        roomText.setFont(Font.font("System", FontWeight.BOLD, 13));
        StackPane room = new StackPane(roomBg, roomText);

        Rectangle leafRect = new Rectangle(110, 165, Color.web("#5b3a25"));
        leafRect.setArcWidth(10);
        leafRect.setArcHeight(10);
        leafRect.setStroke(Color.web("#3e2617"));
        leafRect.setStrokeWidth(3);
        Circle knob = new Circle(94, 95, 6, Color.web("#d4a84b"));
        Pane leaf = new Pane(leafRect, knob);
        leaf.setMaxSize(110, 165);
        leaf.getTransforms().add(d.scale);

        Label plate = new Label(String.valueOf(n));
        plate.setStyle("-fx-background-color: #d4a84b; -fx-background-radius: 4; -fx-padding: 1 8 1 8;"
                + "-fx-text-fill: #2a1d08; -fx-font-size: 16; -fx-font-weight: bold;");
        StackPane.setAlignment(plate, Pos.TOP_CENTER);
        StackPane.setMargin(plate, new Insets(10, 0, 0, 0));

        d.node.getChildren().addAll(room, leaf, plate);
        d.node.setOnMouseClicked(e -> { if (current != null) tryKey(d); }); // запасной вариант: клик по двери
        return d;
    }

    private Group buildHeldKey() {
        Group held = makeKey(current, false);
        held.setScaleX(1.5);
        held.setScaleY(1.5);
        held.setCursor(Cursor.OPEN_HAND);
        StackPane.setAlignment(held, Pos.BOTTOM_CENTER);
        StackPane.setMargin(held, new Insets(0, 0, 40, 0));
        double[] off = new double[2];

        held.setOnMousePressed(e -> {
            off[0] = e.getSceneX() - held.getTranslateX();
            off[1] = e.getSceneY() - held.getTranslateY();
            held.setCursor(Cursor.CLOSED_HAND);
        });
        held.setOnMouseDragged(e -> {
            held.setTranslateX(e.getSceneX() - off[0]);
            held.setTranslateY(e.getSceneY() - off[1]);
            Door under = doorAt(e.getSceneX(), e.getSceneY());
            for (Door d : doors) d.node.setEffect(d == under ? new DropShadow(24, Color.GOLD) : null);
        });
        held.setOnMouseReleased(e -> {
            held.setCursor(Cursor.OPEN_HAND);
            Door under = doorAt(e.getSceneX(), e.getSceneY());
            for (Door d : doors) d.node.setEffect(null);
            if (under != null) tryKey(under);
            if (current != null) { // ключ вернулся на место
                new Timeline(new KeyFrame(Duration.millis(250),
                        new KeyValue(held.translateXProperty(), 0),
                        new KeyValue(held.translateYProperty(), 0))).play();
            } else {
                held.setVisible(false);
            }
        });
        return held;
    }

    private Door doorAt(double sx, double sy) {
        for (Door d : doors) {
            Bounds b = d.node.localToScene(d.node.getBoundsInLocal());
            if (b.contains(sx, sy)) return d;
        }
        return null;
    }

    private void tryKey(Door d) {
        if (current == null || d.open) return;
        if (d.n == current) {
            d.open = true;
            new Timeline(new KeyFrame(Duration.millis(800),
                    new KeyValue(d.scale.xProperty(), 0.08, Interpolator.EASE_BOTH))).play();
            busy.add(d.n);
            say("Дверь " + d.n + " открыта! Добро пожаловать в " + typeOf(d.n) + " номер. К оплате: "
                    + price(d.n) + " за ночь.", true);
            current = null;
        } else {
            TranslateTransition shake = new TranslateTransition(Duration.millis(60), d.node);
            shake.setByX(8);
            shake.setCycleCount(6);
            shake.setAutoReverse(true);
            shake.setOnFinished(e -> d.node.setTranslateX(0));
            shake.play();
            say("Ключ " + current + " не подходит к двери " + d.n + ".", false);
        }
    }

    private void say(String text, Boolean ok) {
        status.setText(text);
        String bg = ok == null ? "#f3ecd9" : ok ? "#7fcf9a" : "#f4cfc8";
        status.setStyle("-fx-background-color: " + bg + "; -fx-background-radius: 10;"
                + "-fx-text-fill: #1b1b1b; -fx-font-size: 15;");
    }

    // ---------------------------------------------------------------- ключ

    private Group makeKey(int n, boolean broken) {
        Color gold = Color.web(broken ? "#9a7a3a" : "#d4a84b");
        Rectangle tag = new Rectangle(0, 0, 44, 28);
        tag.setArcWidth(8);
        tag.setArcHeight(8);
        tag.setFill(Color.web(broken ? "#d8b4ac" : "#f3ecd9"));
        tag.setStroke(Color.web("#2a1d08"));
        tag.setStrokeWidth(2);
        Text num = new Text(String.valueOf(n));
        num.setFont(Font.font("Serif", FontWeight.BOLD, 17));
        num.setX(22 - num.getLayoutBounds().getWidth() / 2);
        num.setY(20);
        Circle ring = new Circle(22, 44, 10);
        ring.setFill(Color.TRANSPARENT);
        ring.setStroke(gold);
        ring.setStrokeWidth(5);

        if (!broken) {
            Rectangle shaft = new Rectangle(19, 53, 6, 52);
            shaft.setFill(gold);
            Rectangle t1 = new Rectangle(25, 84, 12, 7);
            Rectangle t2 = new Rectangle(25, 95, 9, 7);
            t1.setFill(gold);
            t2.setFill(gold);
            return new Group(shaft, t1, t2, ring, tag, num);
        }
        // сломанный ключ: стержень разломан, нижняя часть отклонилась, на бирке трещина
        Rectangle upper = new Rectangle(19, 53, 6, 22);
        upper.setFill(gold);
        Rectangle lowerShaft = new Rectangle(19, 80, 6, 28);
        Rectangle lt1 = new Rectangle(25, 92, 12, 7);
        Rectangle lt2 = new Rectangle(25, 101, 9, 7);
        lowerShaft.setFill(gold);
        lt1.setFill(gold);
        lt2.setFill(gold);
        Group lower = new Group(lowerShaft, lt1, lt2);
        lower.getTransforms().add(new Rotate(30, 22, 80));
        lower.setTranslateX(9);
        lower.setTranslateY(3);
        Polyline crack = new Polyline(30, 2, 24, 11, 32, 17, 26, 27);
        crack.setFill(null);
        crack.setStroke(Color.web("#b3261e"));
        crack.setStrokeWidth(2);
        return new Group(upper, lower, ring, tag, crack, num);
    }

    public static void main(String[] args) { launch(args); }
}
