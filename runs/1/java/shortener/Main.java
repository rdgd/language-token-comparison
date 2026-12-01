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

public class Main {

    record Link(String url, AtomicLong hits) {}

    record Shortened(String code, String url) {}

    record Stats(String code, String url, long hits) {}

    record ErrorBody(String error) {}

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    private final Map<String, Link> links = new ConcurrentHashMap<>();
    private final AtomicLong counter = new AtomicLong();

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        var app = new Main();
        var server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                app.handle(exchange);
            }
        });
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
    }

    private void handle(HttpExchange exchange) throws IOException {
        var method = exchange.getRequestMethod();
        var path = exchange.getRequestURI().getPath();

        if (method.equals("POST") && path.equals("/shorten")) {
            shorten(exchange);
        } else if (method.equals("GET") && path.startsWith("/stats/")) {
            stats(exchange, path.substring("/stats/".length()));
        } else if (method.equals("GET") && path.length() > 1) {
            redirect(exchange, path.substring(1));
        } else {
            sendJson(exchange, 404, new ErrorBody("not-found"));
        }
    }

    private void shorten(HttpExchange exchange) throws IOException {
        var body = exchange.getRequestBody().readAllBytes();
        JsonNode json;
        try {
            json = MAPPER.readTree(body);
        } catch (JsonProcessingException e) {
            sendJson(exchange, 400, new ErrorBody("invalid-json"));
            return;
        }
        if (json == null || json.isMissingNode()) {
            sendJson(exchange, 400, new ErrorBody("invalid-json"));
            return;
        }

        var url = json.path("url");
        if (!json.isObject() || !url.isTextual() || !isHttpUrl(url.textValue())) {
            sendJson(exchange, 400, new ErrorBody("invalid-url"));
            return;
        }

        var code = Long.toString(counter.incrementAndGet(), 36);
        links.put(code, new Link(url.textValue(), new AtomicLong()));
        sendJson(exchange, 201, new Shortened(code, url.textValue()));
    }

    private void redirect(HttpExchange exchange, String code) throws IOException {
        var link = links.get(code);
        if (link == null) {
            sendJson(exchange, 404, new ErrorBody("not-found"));
            return;
        }
        link.hits().incrementAndGet();
        exchange.getResponseHeaders().set("Location", link.url());
        exchange.sendResponseHeaders(302, -1);
    }

    private void stats(HttpExchange exchange, String code) throws IOException {
        var link = links.get(code);
        if (link == null) {
            sendJson(exchange, 404, new ErrorBody("not-found"));
            return;
        }
        sendJson(exchange, 200, new Stats(code, link.url(), link.hits().get()));
    }

    private static boolean isHttpUrl(String url) {
        return url.startsWith("http://") || url.startsWith("https://");
    }

    private static void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        var bytes = MAPPER.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
