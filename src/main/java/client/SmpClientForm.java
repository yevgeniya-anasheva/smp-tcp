package client;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import protocol.Message;
import protocol.SmpProtocol;

import java.util.List;

/**
 * JavaFX GUI for the SMP client.
 * Scene 1 – Login.  Scene 2 – Messaging.
 */
public class SmpClientForm extends Application {

    private SmpClient client;
    private Stage primaryStage;
    private final ObservableList<Message> messageList = FXCollections.observableArrayList();
    private Label statusLabel;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        this.client = new SmpClient();

        stage.setTitle("SMP Client");
        stage.setScene(createLoginScene());
        stage.setOnCloseRequest(e -> {
            try { if (client != null) client.logoff(); } catch (Exception ignored) {}
            Platform.exit();
        });
        stage.show();
    }

    private Scene createLoginScene() {
        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(25));

        grid.add(new Label("User Name:"), 0, 0);
        TextField userField = new TextField();
        grid.add(userField, 1, 0);

        Button loginBtn = new Button("Log in");
        grid.add(loginBtn, 1, 1);

        Label loginStatus = new Label();
        grid.add(loginStatus, 0, 2, 2, 1);

        loginBtn.setOnAction(e -> {
            String username = userField.getText().trim();
            if (username.isEmpty()) {
                loginStatus.setText("Username is required.");
                return;
            }

            try {
                client.connect("localhost", SmpProtocol.DEFAULT_PORT);
                client.login(username);
                primaryStage.setScene(createMessagingScene());
                primaryStage.setWidth(720);
                primaryStage.setHeight(520);
            } catch (Exception ex) {
                loginStatus.setText("Failed: " + ex.getMessage());
            }
        });

        return new Scene(grid, 300, 150);
    }

    private Scene createMessagingScene() {
        Label userLabel = new Label("Logged in as: " + client.getUsername());
        Button logoffBtn = new Button("Log Off");
        HBox topBar = new HBox(10, userLabel, logoffBtn);

        TableView<Message> table = new TableView<>(messageList);

        TableColumn<Message, String> senderCol = new TableColumn<>("From");
        senderCol.setCellValueFactory(new PropertyValueFactory<>("sender"));
        senderCol.setMaxWidth(150);

        TableColumn<Message, String> contentCol = new TableColumn<>("Message");
        contentCol.setCellValueFactory(new PropertyValueFactory<>("content"));

        table.getColumns().addAll(senderCol, contentCol);
        table.setPlaceholder(new Label("No messages."));

        TextField msgField = new TextField();
        msgField.setPromptText("Type a message ...");
        HBox.setHgrow(msgField, Priority.ALWAYS);
        Button uploadBtn = new Button("Upload");
        HBox uploadRow = new HBox(5, msgField, uploadBtn);

        Button downloadAllBtn = new Button("Download All");
        TextField userFilterField = new TextField();
        userFilterField.setPromptText("Username");
        Button downloadByUserBtn = new Button("Download by User");
        HBox downloadRow = new HBox(5, downloadAllBtn,
                new Separator(Orientation.VERTICAL), userFilterField, downloadByUserBtn);

        statusLabel = new Label("Ready.");
        VBox bottom = new VBox(5, uploadRow, downloadRow, statusLabel);

        BorderPane root = new BorderPane();
        root.setTop(topBar);
        root.setCenter(table);
        root.setBottom(bottom);

        uploadBtn.setOnAction(e -> {
            String msg = msgField.getText().trim();
            if (msg.isEmpty()) { statusLabel.setText("Cannot upload an empty message."); return; }
            try {
                client.upload(msg);
                statusLabel.setText("Message uploaded.");
                msgField.clear();
            } catch (Exception ex) {
                statusLabel.setText("Error: " + ex.getMessage());
            }
        });

        downloadAllBtn.setOnAction(e -> {
            try {
                List<Message> msgs = client.downloadAll();
                messageList.setAll(msgs);
                statusLabel.setText("Downloaded " + msgs.size() + " message(s).");
            } catch (Exception ex) {
                statusLabel.setText("Error: " + ex.getMessage());
            }
        });

        downloadByUserBtn.setOnAction(e -> {
            String targetUser = userFilterField.getText().trim();
            if (targetUser.isEmpty()) { statusLabel.setText("Enter a username."); return; }
            try {
                List<Message> msgs = client.downloadByUser(targetUser);
                messageList.setAll(msgs);
                statusLabel.setText("Downloaded " + msgs.size() + " message(s) from " + targetUser + ".");
                userFilterField.clear();
            } catch (Exception ex) {
                statusLabel.setText("Error: " + ex.getMessage());
            }
        });

        logoffBtn.setOnAction(e -> {
            try {
                client.logoff();
            } catch (Exception ex) {
                ex.printStackTrace();
                System.out.println(ex.getMessage());
            }
            messageList.clear();
            client = new SmpClient();
            primaryStage.setScene(createLoginScene());
            primaryStage.setWidth(300);
            primaryStage.setHeight(150);
        });

        return new Scene(root);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
