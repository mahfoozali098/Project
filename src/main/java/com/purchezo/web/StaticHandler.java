package com.purchezo.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Serves static frontend assets cleanly and safely from the configured root directory.
 */
public class StaticHandler implements HttpHandler {

    private static final Map<String, String> MIME_TYPES = Map.ofEntries(
            Map.entry(".html", "text/html; charset=UTF-8"),
            Map.entry(".css", "text/css; charset=UTF-8"),
            Map.entry(".js", "application/javascript; charset=UTF-8"),
            Map.entry(".json", "application/json; charset=UTF-8"),
            Map.entry(".svg", "image/svg+xml"),
            Map.entry(".png", "image/png"),
            Map.entry(".jpg", "image/jpeg"),
            Map.entry(".jpeg", "image/jpeg"),
            Map.entry(".webp", "image/webp"),
            Map.entry(".ico", "image/x-icon"),
            Map.entry(".txt", "text/plain; charset=UTF-8")
    );

    private final Path rootDir;

    public StaticHandler(String rootPath) {
        this.rootDir = Path.of(rootPath).toAbsolutePath().normalize();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        if (!"GET".equals(method) && !"HEAD".equals(method)) {
            sendText(exchange, 405, "Method Not Allowed");
            return;
        }

        String rawPath = exchange.getRequestURI().getPath();
        if (rawPath == null || "/".equals(rawPath)) {
            rawPath = "/index.html";
        }

        // Prevent directory traversal outside static root
        String rel = rawPath.startsWith("/") ? rawPath.substring(1) : rawPath;
        Path target = rootDir.resolve(rel).normalize();
        if (!target.startsWith(rootDir)) {
            sendText(exchange, 403, "Forbidden");
            return;
        }

        // SPA fallback for client routes (e.g., /shop, /cart, /track, /admin)
        if (!Files.exists(target) || Files.isDirectory(target)) {
            if (!rel.contains(".")) {
                target = rootDir.resolve("index.html");
            } else {
                sendText(exchange, 404, "File not found: " + rawPath);
                return;
            }
        }

        byte[] content = Files.readAllBytes(target);
        String filename = target.getFileName().toString().toLowerCase();
        String contentType = "application/octet-stream";
        int dotIdx = filename.lastIndexOf('.');
        if (dotIdx >= 0) {
            contentType = MIME_TYPES.getOrDefault(filename.substring(dotIdx), contentType);
        }

        exchange.getResponseHeaders().set("Content-Type", contentType);
        if (filename.endsWith(".html")) {
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        } else {
            exchange.getResponseHeaders().set("Cache-Control", "public, max-age=300");
        }

        if ("HEAD".equals(method)) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        exchange.sendResponseHeaders(200, content.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(content);
        }
    }

    private static void sendText(HttpExchange exchange, int status, String msg) throws IOException {
        byte[] bytes = msg.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
