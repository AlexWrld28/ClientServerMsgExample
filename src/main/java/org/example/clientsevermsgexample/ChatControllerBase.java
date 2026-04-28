package org.example.clientsevermsgexample;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.Closeable;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;

public abstract class ChatControllerBase {
    protected static final String CHAT_HOST = "127.0.0.1";
    protected static final int CHAT_PORT = 7001;

    @FXML
    protected AnchorPane ap_main;

    @FXML
    protected Button button_send;

    @FXML
    protected ScrollPane sp_main;

    @FXML
    protected TextField tf_message;

    @FXML
    protected VBox vbox_messages;

    private volatile boolean closing;
    private volatile boolean connected;
    private DataInputStream input;
    private DataOutputStream output;
    private Socket socket;

    protected void configureUi() {
        button_send.setDisable(true);
        button_send.setOnAction(event -> sendMessage());
        tf_message.setOnAction(event -> sendMessage());

        ap_main.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene == null) {
                return;
            }

            if (newScene.getWindow() != null) {
                Stage stage = (Stage) newScene.getWindow();
                stage.setOnCloseRequest(event -> closeConnection());
                return;
            }

            newScene.windowProperty().addListener((windowObservable, oldWindow, newWindow) -> {
                if (newWindow != null) {
                    Stage stage = (Stage) newWindow;
                    stage.setOnCloseRequest(event -> closeConnection());
                }
            });
        });
    }

    protected boolean isClosing() {
        return closing;
    }

    protected boolean isConnected() {
        return connected;
    }

    protected abstract String getLocalName();

    protected abstract String getRemoteName();

    protected final synchronized void attachSocket(Socket socket) throws IOException {
        this.socket = socket;
        input = new DataInputStream(socket.getInputStream());
        output = new DataOutputStream(socket.getOutputStream());
        connected = true;

        Platform.runLater(() -> button_send.setDisable(false));
        startReader();
    }

    private void startReader() {
        Thread readerThread = new Thread(() -> {
            try {
                while (!closing) {
                    String incomingMessage = input.readUTF();
                    addChatMessage(getRemoteName(), incomingMessage, false);
                }
            } catch (IOException e) {
                if (!closing) {
                    addStatusMessage("Connection closed: " + e.getMessage());
                }
            } finally {
                closeConnection();
            }
        }, getLocalName().toLowerCase().replace(" ", "-") + "-reader");

        readerThread.setDaemon(true);
        readerThread.start();
    }

    private void sendMessage() {
        String message = tf_message.getText().trim();
        if (message.isEmpty() || output == null) {
            return;
        }

        try {
            output.writeUTF(message);
            output.flush();
            addChatMessage(getLocalName(), message, true);
            tf_message.clear();
        } catch (IOException e) {
            addStatusMessage("Unable to send message: " + e.getMessage());
            closeConnection();
        }
    }

    protected void addStatusMessage(String message) {
        Platform.runLater(() -> {
            Label label = new Label(message);
            label.setWrapText(true);
            label.setStyle("-fx-text-fill: #555555;");

            HBox row = new HBox(label);
            row.setAlignment(Pos.CENTER);
            row.setPadding(new Insets(5, 10, 5, 10));

            vbox_messages.getChildren().add(row);
            scrollToBottom();
        });
    }

    private void addChatMessage(String sender, String message, boolean localMessage) {
        Platform.runLater(() -> {
            Label label = new Label(sender + ": " + message);
            label.setWrapText(true);
            label.setMaxWidth(280);
            label.setStyle(localMessage
                    ? "-fx-background-color: #d7f0ff; -fx-padding: 8; -fx-background-radius: 8;"
                    : "-fx-background-color: #ececec; -fx-padding: 8; -fx-background-radius: 8;");

            HBox row = new HBox(label);
            row.setAlignment(localMessage ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
            row.setPadding(new Insets(5, 10, 5, 10));

            vbox_messages.getChildren().add(row);
            scrollToBottom();
        });
    }

    private void scrollToBottom() {
        sp_main.layout();
        sp_main.setVvalue(1.0);
    }

    protected synchronized void closeConnection() {
        if (closing) {
            return;
        }

        closing = true;
        connected = false;
        Platform.runLater(() -> button_send.setDisable(true));

        closeQuietly(input);
        closeQuietly(output);
        closeQuietly(socket);
        closeExtraResources();
    }

    protected void closeExtraResources() {
    }

    private void closeQuietly(Closeable closeable) {
        if (closeable == null) {
            return;
        }

        try {
            closeable.close();
        } catch (IOException ignored) {
        }
    }
}
