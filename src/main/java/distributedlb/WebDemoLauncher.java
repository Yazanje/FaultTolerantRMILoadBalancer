package distributedlb;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class WebDemoLauncher {

    private static LoadBalancerImpl loadBalancer;
    private static final AtomicInteger requestCounter = new AtomicInteger(0);

    public static void main(String[] args) throws Exception {
        System.setProperty("java.rmi.server.hostname", "127.0.0.1");

        Registry registry = createOrGetRegistry();

        List<String> servers = Arrays.asList("ServerA", "ServerB", "ServerC");

        loadBalancer = new LoadBalancerImpl(servers);
        registry.rebind("LoadBalancer", loadBalancer);

        registry.rebind("ServerA", new WorkerServer("ServerA", 300, 900, 0.05));
        registry.rebind("ServerB", new WorkerServer("ServerB", 500, 1200, 0.45));
        registry.rebind("ServerC", new WorkerServer("ServerC", 200, 700, 0.10));

        int port = getPort();
        HttpServer httpServer = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);

        httpServer.createContext("/", WebDemoLauncher::home);
        httpServer.createContext("/demo", WebDemoLauncher::demo);
        httpServer.createContext("/status", WebDemoLauncher::status);
        httpServer.createContext("/health", exchange -> sendText(exchange, 200, "OK"));

        httpServer.setExecutor(Executors.newFixedThreadPool(8));
        httpServer.start();

        System.out.println("==================================");
        System.out.println("Fault-Tolerant RMI Load Balancer web demo is running...");
        System.out.println("HTTP port: " + port);
        System.out.println("Registered RMI services: LoadBalancer, ServerA, ServerB, ServerC");
        System.out.println("Open: /demo or /status");
        System.out.println("==================================");
    }

    private static Registry createOrGetRegistry() throws Exception {
        try {
            Registry registry = LocateRegistry.createRegistry(1099);
            System.out.println("RMI Registry created on port 1099");
            return registry;
        } catch (Exception e) {
            System.out.println("RMI Registry already exists. Using existing registry.");
            return LocateRegistry.getRegistry("localhost", 1099);
        }
    }

    private static int getPort() {
        String portValue = System.getenv().getOrDefault("PORT", "8080");
        try {
            return Integer.parseInt(portValue);
        } catch (NumberFormatException e) {
            return 8080;
        }
    }

    private static void home(HttpExchange exchange) throws IOException {
        String html =
                "<!doctype html>" +
                "<html lang=\"en\">" +
                "<head>" +
                "<meta charset=\"utf-8\">" +
                "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">" +
                "<title>Fault-Tolerant RMI Load Balancer</title>" +
                "<style>" +
                "body { font-family: Arial, sans-serif; max-width: 850px; margin: 40px auto; line-height: 1.6; }" +
                "code, pre { background: #f4f4f4; padding: 3px 6px; border-radius: 4px; }" +
                "a { display: inline-block; margin: 8px 8px 8px 0; padding: 10px 14px; background: #111827; color: white; text-decoration: none; border-radius: 6px; }" +
                "</style>" +
                "</head>" +
                "<body>" +
                "<h1>Fault-Tolerant RMI Load Balancer</h1>" +
                "<p>This deployment exposes a small HTTP demo page, while the internal system uses Java RMI.</p>" +
                "<p>Concepts: Java RMI, RMI Registry, Load Balancing, Health Check, Retry + Backoff, Circuit Breaker, Fallback, simulated latency and simulated failure.</p>" +
                "<a href=\"/demo\">Send demo request</a>" +
                "<a href=\"/status\">View load balancer status</a>" +
                "<p>Refresh <code>/demo</code> multiple times to see requests routed to different worker servers and occasional simulated failures.</p>" +
                "</body>" +
                "</html>";

        sendHtml(exchange, 200, html);
    }

    private static void demo(HttpExchange exchange) throws IOException {
        int id = requestCounter.incrementAndGet();
        String requestId = "WEB-REQ-" + id;
        String payload = "Payload from deployed web demo " + id;

        try {
            String response = loadBalancer.handleRequest(requestId, payload);
            String status = loadBalancer.getStatus();

            String html =
                    "<!doctype html>" +
                    "<html lang=\"en\">" +
                    "<head>" +
                    "<meta charset=\"utf-8\">" +
                    "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">" +
                    "<title>Demo Request</title>" +
                    "<style>" +
                    "body { font-family: Arial, sans-serif; max-width: 950px; margin: 40px auto; line-height: 1.6; }" +
                    "pre { background: #f4f4f4; padding: 16px; border-radius: 6px; white-space: pre-wrap; }" +
                    "a { display: inline-block; margin: 8px 8px 8px 0; padding: 10px 14px; background: #111827; color: white; text-decoration: none; border-radius: 6px; }" +
                    "</style>" +
                    "</head>" +
                    "<body>" +
                    "<h1>Demo Request Result</h1>" +
                    "<h2>Response</h2>" +
                    "<pre>" + escapeHtml(response) + "</pre>" +
                    "<h2>Load Balancer Status</h2>" +
                    "<pre>" + escapeHtml(status) + "</pre>" +
                    "<a href=\"/demo\">Send another request</a>" +
                    "<a href=\"/status\">Status only</a>" +
                    "<a href=\"/\">Home</a>" +
                    "</body>" +
                    "</html>";

            sendHtml(exchange, 200, html);
        } catch (Exception e) {
            sendText(exchange, 500, "Demo failed: " + e.getMessage());
        }
    }

    private static void status(HttpExchange exchange) throws IOException {
        try {
            String status = loadBalancer.getStatus();
            sendText(exchange, 200, status);
        } catch (Exception e) {
            sendText(exchange, 500, "Status failed: " + e.getMessage());
        }
    }

    private static void sendHtml(HttpExchange exchange, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendText(HttpExchange exchange, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
