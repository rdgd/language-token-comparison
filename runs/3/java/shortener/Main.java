import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public class Main {

    private static final ObjectMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    record Link(String url, AtomicLong hits) {}

    record ShortenResponse(String code, String url) {}

    record StatsResponse(String code, String url, long hits) {}

    record ErrorResponse(String error) {}

    private final Map<String, Link> links = new ConcurrentHashMap<>();
    private final AtomicLong counter = new AtomicLong();

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", new Main()::handle);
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
            } else if (method.equals("GET") && path.lastIndexOf('/') == 0) {
                redirect(exchange, path.substring(1));
            } else {
                notFound(exchange);
            }
        }
    }

    private void shorten(HttpExchange exchange) throws IOException {
        JsonNode body;
        try {
            body = JSON.readTree(exchange.getRequestBody());
        } catch (JsonProcessingException e) {
            sendJson(exchange, 400, new ErrorResponse("invalid-json"));
            return;
        }
        if (body == null || body.isMissingNode()) {
            sendJson(exchange, 400, new ErrorResponse("invalid-json"));
            return;
        }

        JsonNode url = body.path("url");
        if (!body.isObject() || !url.isTextual() || !isHttpUrl(url.asText())) {
            sendJson(exchange, 400, new ErrorResponse("invalid-url"));
            return;
        }

        String code = Long.toString(counter.incrementAndGet(), 36);
        links.put(code, new Link(url.asText(), new AtomicLong()));
        sendJson(exchange, 201, new ShortenResponse(code, url.asText()));
    }

    private void redirect(HttpExchange exchange, String code) throws IOException {
        Link link = links.get(code);
        if (link == null) {
            notFound(exchange);
            return;
        }
        link.hits().incrementAndGet();
        exchange.getResponseHeaders().set("Location", link.url());
        exchange.sendResponseHeaders(302, -1);
    }

    private void stats(HttpExchange exchange, String code) throws IOException {
        Link link = links.get(code);
        if (link == null) {
            notFound(exchange);
            return;
        }
        sendJson(exchange, 200, new StatsResponse(code, link.url(), link.hits().get()));
    }

    private static boolean isHttpUrl(String url) {
        return url.startsWith("http://") || url.startsWith("https://");
    }

    private static void notFound(HttpExchange exchange) throws IOException {
        sendJson(exchange, 404, new ErrorResponse("not-found"));
    }

    private static void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = JSON.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
