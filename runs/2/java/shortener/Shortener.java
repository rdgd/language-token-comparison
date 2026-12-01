import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public class Shortener {

    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    record Created(String code, String url) {}

    record Stats(String code, String url, long hits) {}

    record ErrorBody(String error) {}

    private static final class Link {
        private final String code;
        private final String url;
        private final AtomicLong hits = new AtomicLong();

        Link(String code, String url) {
            this.code = code;
            this.url = url;
        }
    }

    private final AtomicLong counter = new AtomicLong();
    private final Map<String, Link> links = new ConcurrentHashMap<>();

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        var shortener = new Shortener();

        var server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", shortener::handle);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            if (method.equals("POST") && path.equals("/shorten")) {
                shorten(exchange);
            } else if (method.equals("GET") && path.startsWith("/stats/")) {
                stats(exchange, path.substring("/stats/".length()));
            } else if (method.equals("GET") && path.length() > 1 && path.indexOf('/', 1) == -1) {
                redirect(exchange, path.substring(1));
            } else {
                sendError(exchange, 404, "not-found");
            }
        }
    }

    private void shorten(HttpExchange exchange) throws IOException {
        JsonNode body;
        try {
            body = JSON.readTree(exchange.getRequestBody());
        } catch (JsonProcessingException e) {
            sendError(exchange, 400, "invalid-json");
            return;
        }
        if (body == null || body.isMissingNode()) {
            sendError(exchange, 400, "invalid-json");
            return;
        }

        JsonNode url = body.get("url");
        if (!body.isObject() || url == null || !url.isTextual() || !isHttpUrl(url.textValue())) {
            sendError(exchange, 400, "invalid-url");
            return;
        }

        String code = Long.toString(counter.incrementAndGet(), 36);
        links.put(code, new Link(code, url.textValue()));
        send(exchange, 201, new Created(code, url.textValue()));
    }

    private void redirect(HttpExchange exchange, String code) throws IOException {
        Link link = links.get(code);
        if (link == null) {
            sendError(exchange, 404, "not-found");
            return;
        }
        link.hits.incrementAndGet();
        exchange.getResponseHeaders().set("Location", link.url);
        exchange.sendResponseHeaders(302, -1);
    }

    private void stats(HttpExchange exchange, String code) throws IOException {
        Link link = links.get(code);
        if (link == null) {
            sendError(exchange, 404, "not-found");
            return;
        }
        send(exchange, 200, new Stats(link.code, link.url, link.hits.get()));
    }

    private static boolean isHttpUrl(String url) {
        return url.startsWith("http://") || url.startsWith("https://");
    }

    private static void sendError(HttpExchange exchange, int status, String error) throws IOException {
        send(exchange, status, new ErrorBody(error));
    }

    private static void send(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = JSON.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
