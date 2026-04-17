package server;

import protocol.Message;
import protocol.SmpProtocol;
import java.util.List;

/**
 * This module is to be used with a concurrent Echo server.
 * Its run method carries out the logic of a client session.
 * @author M. L. Liu
 * Edited by Yevgeniya Anasheva
 * Includes logic for handling each client
 */
class SmpServerThread implements Runnable {

    private final MyStreamSocket socket;
    private final MessageList   store;
    private String loggedInUser;

    SmpServerThread(MyStreamSocket socket, MessageList store) {
        this.socket = socket;
        this.store  = store;
    }

    @Override
    public void run() {
        try {
            boolean done = false;
            while (!done) {
                String raw = socket.receiveMessage();

                raw = raw.trim();
                if (raw.isEmpty()) continue;

                System.out.println("Received: " + raw);

                int code;
                String content;
                try {
                    String[] request = raw.split(" ", 2);
                    code = Integer.parseInt(request[0]);
                    content = request.length > 1 ? request[1] : "";
                } catch (NumberFormatException e) {
                    send(SmpProtocol.UNKNOWN_REQUEST, "Unknown request");
                    continue;
                }

                switch (code) {
                    case SmpProtocol.LOGIN_REQUEST:
                        handleLogin(content);
                        break;
                    case SmpProtocol.UPLOAD_REQUEST:
                        handleUpload(content);
                        break;
                    case SmpProtocol.DOWNLOAD_ALL_REQUEST:
                        handleDownloadAll();
                        break;
                    case SmpProtocol.DOWNLOAD_ONE_REQUEST:
                        handleDownloadByUser(content);
                        break;
                    case SmpProtocol.LOGOFF_REQUEST:
                        handleLogoff();
                        done = true;
                        break;
                    default:
                        send(SmpProtocol.UNKNOWN_REQUEST, "Unrecognised request code");
                        break;
                }
            }
        } catch (Exception e) {
            System.out.println("Session error: " + e.getMessage());
        } finally {
            try {
                socket.close();
                System.out.println("Session closed");
            } catch (Exception ex) {
                ex.printStackTrace();
                System.out.println("Session error: " + ex.getMessage());
            }
        }
    }

    private void handleLogin(String args) throws Exception {
        String username = args.trim();
        if (username.isEmpty()) {
            send(SmpProtocol.LOGIN_FAILURE, "Username required");
            return;
        }
        loggedInUser = username;
        System.out.println("User logged in: " + loggedInUser);
        send(SmpProtocol.LOGIN_SUCCESS, loggedInUser);
    }

    private void handleUpload(String args) throws Exception {
        if (args.isBlank()) {
            send(SmpProtocol.UPLOAD_FAILURE, "Empty message");
            return;
        }
        store.addMessage(loggedInUser, args);
        System.out.println("Stored message from " + loggedInUser);
        send(SmpProtocol.UPLOAD_SUCCESS, "Message stored");
    }

    private void handleDownloadAll() throws Exception {
        List<Message> all = store.getAllMessages();
        send(SmpProtocol.DOWNLOAD_ALL_SUCCESS, String.valueOf(all.size()));
        for (Message m : all) {
            socket.sendMessage(formatMessage(m));
        }
    }

    private void handleDownloadByUser(String args) throws Exception {
        String targetUser = args.trim();
        if (targetUser.isEmpty()) {
            send(SmpProtocol.DOWNLOAD_ONE_FAILURE, "Username required");
            return;
        }
        List<Message> userMsgs = store.getMessagesBySender(targetUser);
        if (userMsgs.isEmpty()) {
            send(SmpProtocol.DOWNLOAD_ONE_FAILURE, "No messages found for user " + targetUser);
            return;
        }
        send(SmpProtocol.DOWNLOAD_ONE_SUCCESS, String.valueOf(userMsgs.size()));
        for (Message m : userMsgs) {
            socket.sendMessage(formatMessage(m));
        }
    }

    private void handleLogoff() throws Exception {
        System.out.println("User logged off: " + loggedInUser);
        socket.sendMessage(String.valueOf(SmpProtocol.LOGOFF_SUCCESS));
        loggedInUser = null;
    }

    private String formatMessage(Message m) {
        return m.getSender() + SmpProtocol.FIELD_SEP + m.getContent();
    }

    private void send(int code, String payload) throws Exception {
        socket.sendMessage(code + " " + payload);
    }
}
