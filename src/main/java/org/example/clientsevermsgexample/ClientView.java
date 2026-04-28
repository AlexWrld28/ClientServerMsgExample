package org.example.clientsevermsgexample;

import javafx.fxml.FXML;

import java.io.IOException;
import java.net.Socket;

public class ClientView extends ChatControllerBase {
    @FXML
    private void initialize() {
        configureUi();
        addStatusMessage("Waiting for the server on localhost:" + CHAT_PORT + "...");
        startClientConnection();
    }

    @Override
    protected String getLocalName() {
        return "User 1";
    }

    @Override
    protected String getRemoteName() {
        return "User 2";
    }

    private void startClientConnection() {
        Thread connectorThread = new Thread(() -> {
            while (!isClosing() && !isConnected()) {
                try {
                    Socket socket = new Socket(CHAT_HOST, CHAT_PORT);
                    attachSocket(socket);
                    addStatusMessage("Connected to localhost:" + CHAT_PORT);
                    return;
                } catch (IOException e) {
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException interruptedException) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }, "chat-client-connector");

        connectorThread.setDaemon(true);
        connectorThread.start();
    }
}
