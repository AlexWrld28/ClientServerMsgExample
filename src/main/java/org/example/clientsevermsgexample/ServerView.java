package org.example.clientsevermsgexample;

import javafx.fxml.FXML;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class ServerView extends ChatControllerBase {
    private ServerSocket serverSocket;

    @FXML
    private void initialize() {
        configureUi();
        addStatusMessage("Waiting for a client on localhost:" + CHAT_PORT + "...");
        startServer();
    }

    @Override
    protected String getLocalName() {
        return "User 2";
    }

    @Override
    protected String getRemoteName() {
        return "User 1";
    }

    private void startServer() {
        Thread serverThread = new Thread(() -> {
            try {
                serverSocket = new ServerSocket(CHAT_PORT, 1, InetAddress.getByName(CHAT_HOST));
                Socket socket = serverSocket.accept();
                attachSocket(socket);
                addStatusMessage("Client connected on localhost:" + CHAT_PORT);
            } catch (IOException e) {
                if (!isClosing()) {
                    addStatusMessage("Server error: " + e.getMessage());
                }
            }
        }, "chat-server-listener");

        serverThread.setDaemon(true);
        serverThread.start();
    }

    @Override
    protected void closeExtraResources() {
        if (serverSocket == null) {
            return;
        }

        try {
            serverSocket.close();
        } catch (IOException ignored) {
        }
    }
}
