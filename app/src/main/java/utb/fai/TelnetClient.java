package utb.fai;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class TelnetClient {
    private final String serverIp;
    private final int port;

    public TelnetClient(String serverIp, int port) {
        this.serverIp = serverIp;
        this.port = port;
    }

    public void run() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(serverIp, port), 5000);
            socket.setSoTimeout(200);
            Thread sender = new Thread(() -> send(socket), "telnet-sender");
            sender.setDaemon(true);
            sender.start();
            // The main thread receives independently of the sender.
            InputStream input = socket.getInputStream();
            byte[] buffer = new byte[4096];
            while (!socket.isClosed()) {
                int available = input.available();
                // A bounded read also detects remote EOF when available() is zero.
                try {
                    int count = input.read(buffer, 0, available > 0 ? Math.min(available, buffer.length) : 1);
                    if (count < 0) break;
                    System.out.write(buffer, 0, count);
                    System.out.flush();
                } catch (SocketTimeoutException ignored) {
                    Thread.sleep(20);
                }
            }
        } catch (IOException e) {
            if (!(e instanceof SocketException && "Socket closed".equalsIgnoreCase(e.getMessage())))
                System.err.println("Connection error: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void send(Socket socket) {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        try {
            OutputStream output = socket.getOutputStream();
            while (!socket.isClosed()) {
                if (System.in.available() == 0) {
                    Thread.sleep(20);
                    continue;
                }
                int value = System.in.read();
                if (value < 0) break;
                line.write(value);
                if (value == '\n') {
                    byte[] message = line.toByteArray();
                    line.reset();
                    String command = new String(message, StandardCharsets.UTF_8);
                    if (command.equals("/QUIT\n") || command.equals("/QUIT\r\n")) {
                        socket.close();
                        return;
                    }
                    output.write(message);
                    output.flush();
                }
            }
        } catch (IOException e) {
            if (!socket.isClosed()) System.err.println("Send error: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            try { socket.close(); } catch (IOException ignored) { }
        }
    }
}
