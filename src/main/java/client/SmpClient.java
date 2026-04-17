package client;

import protocol.Message;
import protocol.SmpProtocol;
import server.MyStreamSocket;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.IOException;
import java.net.InetAddress;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;

/**
 * Client-side handler for different operations (login, upload, download, logoff).
 */
public class SmpClient {

    private MyStreamSocket socket;
    private String username;

    public void connect(String host, int port) throws Exception {
        // Trust all certificates (safe for localhost with self-signed cert)
        TrustManager[] trustAll = { new X509TrustManager() {
            public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
            public void checkClientTrusted(X509Certificate[] c, String t) {}
            public void checkServerTrusted(X509Certificate[] c, String t) {}
        }};

        SSLContext sc = SSLContext.getInstance("TLS");
        sc.init(null, trustAll, null);

        SSLSocket ssl = (SSLSocket) sc.getSocketFactory()
                .createSocket(InetAddress.getByName(host), port);
        ssl.startHandshake();
        socket = new MyStreamSocket(ssl);
    }

    public void login(String username) throws IOException {
        socket.sendMessage(SmpProtocol.LOGIN_REQUEST + " " + username);
        checkSuccessCode(SmpProtocol.LOGIN_SUCCESS);
        this.username = username;
    }

    public void upload(String message) throws IOException {
        socket.sendMessage(SmpProtocol.UPLOAD_REQUEST + " " + message);
        checkSuccessCode(SmpProtocol.UPLOAD_SUCCESS);
    }

    public List<Message> downloadAll() throws IOException {
        socket.sendMessage(String.valueOf(SmpProtocol.DOWNLOAD_ALL_REQUEST));
        String header = checkSuccessCode(SmpProtocol.DOWNLOAD_ALL_SUCCESS);
        return readMessageList(header);
    }

    public List<Message> downloadByUser(String targetUser) throws IOException {
        socket.sendMessage(SmpProtocol.DOWNLOAD_ONE_REQUEST + " " + targetUser);
        String header = checkSuccessCode(SmpProtocol.DOWNLOAD_ONE_SUCCESS);
        return readMessageList(header);
    }

    public void logoff() throws IOException {
        socket.sendMessage(String.valueOf(SmpProtocol.LOGOFF_REQUEST));
        socket.receiveMessage();
        username = null;
        socket.close();
    }

    public String getUsername() { return username; }

    private String checkSuccessCode(int expectedCode) throws IOException {
        String response = socket.receiveMessage();
        if (response == null)
            throw new IOException("No response from server");

        int code = SmpProtocol.getCode(response);
        if (code != expectedCode) {
            String payload = SmpProtocol.getContent(response);
            throw new IOException(payload.isEmpty() ? "Server error " + code : payload);
        }
        return response;
    }

    private List<Message> readMessageList(String header) throws IOException {
        int count = Integer.parseInt(SmpProtocol.getContent(header));
        List<Message> messages = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String line = socket.receiveMessage();
            if (line != null) {
                String[] fields = line.split(SmpProtocol.FIELD_SEP, 2);
                String sender  = fields[0];
                String content = fields.length > 1 ? fields[1] : "";
                messages.add(new Message(sender, content));
            }
        }
        return messages;
    }
}
