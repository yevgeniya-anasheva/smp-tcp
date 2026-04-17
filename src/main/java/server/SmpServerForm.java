package server;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import protocol.SmpProtocol;

import java.io.OutputStream;
import java.io.PrintStream;

/**
 * JavaFX GUI for the SMP server.
 * Redirects System.out so all println output appears in the TextArea
 */
public class SmpServerForm extends Application {

    private TextArea logArea;

    @Override
    public void start(Stage stage) {
        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setWrapText(true);

        //Redirect System.out to write into the TextArea
        PrintStream original = System.out;
        System.setOut(new PrintStream(new OutputStream() {
            private final StringBuilder line = new StringBuilder();

            @Override
            public void write(int b) {
                if (b == '\n') {
                    String text = line.toString();
                    line.setLength(0);
                    original.println(text);
                    Platform.runLater(() -> logArea.appendText(text + "\n"));
                } else if (b != '\r') {
                    line.append((char) b);
                }
            }
        }, true));

        BorderPane root = new BorderPane(logArea);
        stage.setTitle("SMP Server");
        stage.setScene(new Scene(root, 600, 400));
        stage.setOnCloseRequest(e -> {
            System.setOut(original);
            Platform.exit();
            System.exit(0);
        });
        stage.show();

        int port = SmpProtocol.DEFAULT_PORT;
        var params = getParameters().getRaw();
        if (!params.isEmpty()) {
            port = Integer.parseInt(params.get(0));
        }

        int finalPort = port;
        new Thread(() -> {
            try {
                SmpServer.start(finalPort);
            } catch (Exception ex) {
                System.out.println("Server error: " + ex.getMessage());
            }
        }).start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
