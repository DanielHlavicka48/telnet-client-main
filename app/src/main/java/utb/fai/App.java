package utb.fai;

public class App {
    public static void main(String[] args) {
        if (args.length != 2) {
            System.err.println("Usage: java -jar app.jar <host> <port>");
            return;
        }
        try {
            int port = Integer.parseInt(args[1]);
            if (port < 1 || port > 65535) throw new IllegalArgumentException("Invalid port");
            new TelnetClient(args[0], port).run();
        } catch (IllegalArgumentException e) {
            System.err.println("Invalid connection parameters: " + e.getMessage());
        }
    }
}
