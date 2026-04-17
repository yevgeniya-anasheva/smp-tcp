package server;

import protocol.SmpProtocol;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import java.io.File;
import java.io.FileInputStream;
import java.net.Socket;
import java.security.KeyStore;

/**
 * Concurrent SMP server secured with SSL/TLS
 */
public class SmpServer {

    static final String KEYSTORE_FILE = "smpkeystore.jks";
    static final String PASSWORD = "654321";

    //Load the keystore and create an SSLContext for the server
    private static SSLContext configureSSL() throws Exception {
        char[] pass = PASSWORD.toCharArray();

        KeyStore ks = KeyStore.getInstance("JKS");
        ks.load(new FileInputStream(KEYSTORE_FILE), pass);

        KeyManagerFactory kmf = KeyManagerFactory.getInstance("SunX509");
        kmf.init(ks, pass);

        SSLContext sc = SSLContext.getInstance("TLS");
        sc.init(kmf.getKeyManagers(), null, null);
        return sc;
    }

    // Generate the keystore if missing
    private static void ensureKeyStore() throws Exception {
        File ksFile = new File(KEYSTORE_FILE);
        if (ksFile.exists()) {
            try (FileInputStream fis = new FileInputStream(ksFile)) {
                KeyStore ks = KeyStore.getInstance("JKS");
                ks.load(fis, PASSWORD.toCharArray());
                return;
            } catch (Exception e) {
                System.out.println("Keystore password mismatch or invalid file — recreating " + KEYSTORE_FILE);
                if (!ksFile.delete())
                    throw new RuntimeException("Could not delete old keystore: " + ksFile.getAbsolutePath());
            }
        }

        System.out.println("Generating keystore ...");

        String keytool = System.getProperty("java.home")
                + File.separator + "bin" + File.separator + "keytool";

        ProcessBuilder pb = new ProcessBuilder(
                keytool, "-genkeypair",
                "-alias", "smpserver",
                "-keyalg", "RSA",
                "-keystore", KEYSTORE_FILE,
                "-storepass", PASSWORD,
                "-keypass", PASSWORD,
                "-dname", "CN=localhost"
        );
        pb.inheritIO();
        int exit = pb.start().waitFor();
        if (exit != 0) throw new RuntimeException("keytool failed");

        System.out.println("Keystore created.");
    }

    // Start the server accept loop
    public static void start(int port) throws Exception {
        ensureKeyStore();

        SSLContext sslContext = configureSSL();
        SSLServerSocket serverSocket = (SSLServerSocket)
                sslContext.getServerSocketFactory().createServerSocket(port);

        MessageList store = new MessageList();

        System.out.println("Server listening on port " + port);

        while (true) {
            System.out.println("Waiting for a connection ...");
            Socket clientSocket = serverSocket.accept();
            System.out.println("Connection accepted from " + clientSocket.getInetAddress());

            MyStreamSocket streamSocket = new MyStreamSocket(clientSocket);
            Thread thread = new Thread(new SmpServerThread(streamSocket, store));
            thread.start();
        }
    }

    public static void main(String[] args) {
        int port = SmpProtocol.DEFAULT_PORT;
        if (args.length >= 1) {
            port = Integer.parseInt(args[0]);
        }
        try {
            start(port);
        } catch (Exception e) {
            System.err.println("Server error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
