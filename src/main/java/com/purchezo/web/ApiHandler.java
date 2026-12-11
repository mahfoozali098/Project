package com.purchezo.web;

import com.purchezo.model.*;
import com.purchezo.store.DataStore;
import com.purchezo.util.JsonCodec;
import com.purchezo.util.SecurityUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * REST API controller for all /api/* endpoints.
 */
public class ApiHandler implements HttpHandler {

    private final DataStore store = DataStore.getInstance();
    private final Instant startedAt = Instant.now();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("OPTIONS".equals(method)) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        String path = exchange.getRequestURI().getPath();
        Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());

        try {
            if ("/api/health".equals(path) && "GET".equals(method)) {
                handleHealth(exchange);
                return;
            }
            if ("/api/categories".equals(path) && "GET".equals(method)) {
                sendJson(exchange, 200, Map.of("categories", store.getCategorySummaries()));
                return;
            }
            if ("/api/products".equals(path)) {
                if ("GET".equals(method)) {
                    handleListProducts(exchange, query);
                } else if ("POST".equals(method)) {
                    handleCreateProduct(exchange);
                } else {
                    sendError(exchange, 405, "Method not allowed");
                }
                return;
            }
            if (path.startsWith("/api/products/")) {
                handleProductSubroutes(exchange, method, path);
                return;
            }
            if ("/api/cart/quote".equals(path) && "POST".equals(method)) {
                handleCartQuote(exchange);
                return;
            }
            if ("/api/coupons/validate".equals(path) && "GET".equals(method)) {
                String code = query.getOrDefault("code", "");
                double subtotal = parseDoubleOr(query.get("subtotal"), 0.0);
                sendJson(exchange, 200, store.validateCoupon(code, subtotal));
                return;
            }
            if ("/api/orders".equals(path)) {
                if ("GET".equals(method)) {
                    handleListOrders(exchange, query);
                } else if ("POST".equals(method)) {
                    handlePlaceOrder(exchange);
                } else {
                    sendError(exchange, 405, "Method not allowed");
                }
                return;
            }
            if (path.startsWith("/api/orders/")) {
                handleOrderSubroutes(exchange, method, path);
                return;
            }
            if ("/api/auth/register".equals(path) && "POST".equals(method)) {
                handleRegister(exchange);
                return;
            }
            if ("/api/auth/login".equals(path) && "POST".equals(method)) {
                handleLogin(exchange);
                return;
            }
            if ("/api/auth/logout".equals(path) && "POST".equals(method)) {
                SecurityUtil.invalidateSession(exchange.getRequestHeaders().getFirst("Authorization"));
                sendJson(exchange, 200, Map.of("ok", true));
                return;
            }
            if ("/api/auth/me".equals(path) && "GET".equals(method)) {
                SecurityUtil.Session session = requireAuth(exchange);
                if (session == null) return;
                Map<String, Object> user = new LinkedHashMap<>();
                user.put("id", session.userId());
                user.put("email", session.email());
                user.put("name", session.name());
                user.put("role", session.role());
                sendJson(exchange, 200, Map.of("user", user));
                return;
            }
            if ("/api/contact".equals(path) && "POST".equals(method)) {
                handleContact(exchange);
                return;
            }
            if ("/api/admin/dashboard".equals(path) && "GET".equals(method)) {
                if (!requireAdmin(exchange)) return;
                sendJson(exchange, 200, store.getDashboardStats());
                return;
            }

            sendError(exchange, 404, "API endpoint not found: " + path);
        } catch (IllegalArgumentException e) {
            sendError(exchange, 400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            sendError(exchange, 500, "Internal server error: " + e.getMessage());
        }
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("status", "UP");
        out.put("service", "Purchezo Java E-Commerce Backend");
        out.put("javaVersion", System.getProperty("java.version"));
        out.put("uptimeSeconds", Duration.between(startedAt, Instant.now()).getSeconds());
        out.put("timestamp", Instant.now().toString());
        sendJson(exchange, 200, out);
    }

    private void handleListProducts(HttpExchange exchange, Map<String, String> query) throws IOException {
        String category = query.get("category");
        String search = query.get("search");
        String sort = query.get("sort");
        Double minPrice = parseDoubleNullable(query.get("minPrice"));
        Double maxPrice = parseDoubleNullable(query.get("maxPrice"));
        Boolean inStockOnly = "true".equalsIgnoreCase(query.get("inStock")) ? Boolean.TRUE : null;
        Boolean featuredOnly = "true".equalsIgnoreCase(query.get("featured")) ? Boolean.TRUE : null;

        List<Product> filtered = store.queryProducts(category, search, sort, minPrice, maxPrice, inStockOnly, featuredOnly);

        int page = Math.max(1, parseIntOr(query.get("page"), 1));
        int limit = Math.max(1, Math.min(100, parseIntOr(query.get("limit"), 100)));
        int total = filtered.size();
        int fromIdx = Math.min((page - 1) * limit, total);
        int toIdx = Math.min(fromIdx + limit, total);

        List<Map<String, Object>> items = new ArrayList<>();
        for (Product p : filtered.subList(fromIdx, toIdx)) {
            items.add(DataStore.productToMap(p));
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("products", items);
        res.put("total", total);
        res.put("page", page);
        res.put("limit", limit);
        res.put("totalPages", Math.max(1, (int) Math.ceil((double) total / limit)));
        sendJson(exchange, 200, res);
    }

    private void handleCreateProduct(HttpExchange exchange) throws IOException {
        if (!requireAdmin(exchange)) return;
        Map<String, Object> body = readJsonBody(exchange);
        Product created = store.createProduct(body);
        sendJson(exchange, 201, Map.of("product", DataStore.productToMap(created)));
    }

    private void handleProductSubroutes(HttpExchange exchange, String method, String path) throws IOException {
        String rest = path.substring("/api/products/".length());
        if (rest.endsWith("/reviews")) {
            String idPart = rest.substring(0, rest.length() - "/reviews".length());
            int productId = parseIntOr(idPart, -1);
            if (productId < 0) {
                sendError(exchange, 400, "Invalid product ID");
                return;
            }
            if ("GET".equals(method)) {
                List<Map<String, Object>> list = new ArrayList<>();
                for (Review r : store.getReviewsForProduct(productId)) list.add(DataStore.reviewToMap(r));
                sendJson(exchange, 200, Map.of("reviews", list));
            } else if ("POST".equals(method)) {
                Map<String, Object> body = readJsonBody(exchange);
                String author = JsonCodec.asString(body.get("authorName"), "Verified Buyer");
                int rating = JsonCodec.asInt(body.get("rating"), 5);
                String comment = JsonCodec.asString(body.get("comment"), "");
                Review created = store.addReview(productId, author, rating, comment);
                Product updated = store.getProduct(productId);
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("review", DataStore.reviewToMap(created));
                res.put("product", DataStore.productToMap(updated));
                sendJson(exchange, 201, res);
            } else {
                sendError(exchange, 405, "Method not allowed");
            }
            return;
        }

        int productId = parseIntOr(rest, -1);
        if (productId < 0) {
            sendError(exchange, 400, "Invalid product ID");
            return;
        }
        if ("GET".equals(method)) {
            Product p = store.getProduct(productId);
            if (p == null) {
                sendError(exchange, 404, "Product not found");
                return;
            }
            List<Map<String, Object>> revMaps = new ArrayList<>();
            for (Review r : store.getReviewsForProduct(productId)) revMaps.add(DataStore.reviewToMap(r));
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("product", DataStore.productToMap(p));
            res.put("reviews", revMaps);
            sendJson(exchange, 200, res);
        } else if ("PUT".equals(method)) {
            if (!requireAdmin(exchange)) return;
            Map<String, Object> body = readJsonBody(exchange);
            Product updated = store.updateProduct(productId, body);
            if (updated == null) {
                sendError(exchange, 404, "Product not found");
                return;
            }
            sendJson(exchange, 200, Map.of("product", DataStore.productToMap(updated)));
        } else if ("DELETE".equals(method)) {
            if (!requireAdmin(exchange)) return;
            boolean deleted = store.deleteProduct(productId);
            if (!deleted) {
                sendError(exchange, 404, "Product not found");
                return;
            }
            sendJson(exchange, 200, Map.of("deleted", true, "id", productId));
        } else {
            sendError(exchange, 405, "Method not allowed");
        }
    }

    private void handleCartQuote(HttpExchange exchange) throws IOException {
        Map<String, Object> body = readJsonBody(exchange);
        List<Object> items = JsonCodec.asList(body.get("items"));
        String couponCode = JsonCodec.asString(body.get("couponCode"), "");
        sendJson(exchange, 200, store.calculateQuote(items, couponCode));
    }

    private void handleListOrders(HttpExchange exchange, Map<String, String> query) throws IOException {
        SecurityUtil.Session session = SecurityUtil.getSession(exchange.getRequestHeaders().getFirst("Authorization"));
        String emailParam = query.get("email");
        List<Order> list;
        if (session != null && "ADMIN".equalsIgnoreCase(session.role())) {
            list = store.getOrders(emailParam);
        } else if (session != null) {
            list = store.getOrders(session.email());
        } else if (emailParam != null && !emailParam.isBlank()) {
            list = store.getOrders(emailParam);
        } else {
            sendError(exchange, 401, "Sign in or provide an order email to view order history.");
            return;
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Order o : list) out.add(DataStore.orderToMap(o));
        sendJson(exchange, 200, Map.of("orders", out));
    }

    private void handlePlaceOrder(HttpExchange exchange) throws IOException {
        Map<String, Object> body = readJsonBody(exchange);
        Order order = store.placeOrder(body);
        sendJson(exchange, 201, Map.of("order", DataStore.orderToMap(order)));
    }

    private void handleOrderSubroutes(HttpExchange exchange, String method, String path) throws IOException {
        String rest = path.substring("/api/orders/".length());
        if (rest.endsWith("/status") && ("PATCH".equals(method) || "PUT".equals(method))) {
            if (!requireAdmin(exchange)) return;
            String id = rest.substring(0, rest.length() - "/status".length());
            Map<String, Object> body = readJsonBody(exchange);
            String status = JsonCodec.asString(body.get("status"), "");
            Order updated = store.updateOrderStatus(id, status);
            if (updated == null) {
                sendError(exchange, 404, "Order not found");
                return;
            }
            sendJson(exchange, 200, Map.of("order", DataStore.orderToMap(updated)));
            return;
        }

        if ("GET".equals(method)) {
            Order order = store.getOrder(rest);
            if (order == null) {
                sendError(exchange, 404, "Order not found: " + rest);
                return;
            }
            sendJson(exchange, 200, Map.of("order", DataStore.orderToMap(order)));
            return;
        }
        sendError(exchange, 405, "Method not allowed");
    }

    private void handleRegister(HttpExchange exchange) throws IOException {
        Map<String, Object> body = readJsonBody(exchange);
        String name = JsonCodec.asString(body.get("name"), "");
        String email = JsonCodec.asString(body.get("email"), "");
        String password = JsonCodec.asString(body.get("password"), "");
        User user = store.registerUser(name, email, password);
        String token = SecurityUtil.createSession(user.getId(), user.getEmail(), user.getName(), user.getRole());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("token", token);
        res.put("user", DataStore.userToPublicMap(user));
        sendJson(exchange, 201, res);
    }

    private void handleLogin(HttpExchange exchange) throws IOException {
        Map<String, Object> body = readJsonBody(exchange);
        String email = JsonCodec.asString(body.get("email"), "");
        String password = JsonCodec.asString(body.get("password"), "");
        User user = store.authenticateUser(email, password);
        if (user == null) {
            sendError(exchange, 401, "Invalid email or password.");
            return;
        }
        String token = SecurityUtil.createSession(user.getId(), user.getEmail(), user.getName(), user.getRole());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("token", token);
        res.put("user", DataStore.userToPublicMap(user));
        sendJson(exchange, 200, res);
    }

    private void handleContact(HttpExchange exchange) throws IOException {
        Map<String, Object> body = readJsonBody(exchange);
        String name = JsonCodec.asString(body.get("name"), "");
        String email = JsonCodec.asString(body.get("email"), "");
        String subject = JsonCodec.asString(body.get("subject"), "");
        String message = JsonCodec.asString(body.get("message"), "");
        ContactMessage saved = store.addContactMessage(name, email, subject, message);
        sendJson(exchange, 201, Map.of(
                "ok", true,
                "ticketId", "MSG-" + saved.getId(),
                "message", "Thanks for reaching out! Our Purchezo concierge team will reply shortly."
        ));
    }

    // ==================== AUTH & HTTP HELPERS ====================

    private SecurityUtil.Session requireAuth(HttpExchange exchange) throws IOException {
        SecurityUtil.Session session = SecurityUtil.getSession(exchange.getRequestHeaders().getFirst("Authorization"));
        if (session == null) {
            sendError(exchange, 401, "Authentication required.");
            return null;
        }
        return session;
    }

    private boolean requireAdmin(HttpExchange exchange) throws IOException {
        SecurityUtil.Session session = requireAuth(exchange);
        if (session == null) return false;
        if (!"ADMIN".equalsIgnoreCase(session.role())) {
            sendError(exchange, 403, "Administrator access required.");
            return false;
        }
        return true;
    }

    private static Map<String, Object> readJsonBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            String raw = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return JsonCodec.parseObject(raw);
        }
    }

    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    private static void sendJson(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] bytes = JsonCodec.stringify(payload, false).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendError(HttpExchange exchange, int status, String message) throws IOException {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("error", message);
        err.put("status", status);
        sendJson(exchange, status, err);
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> map = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) return map;
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            } else if (!pair.isEmpty()) {
                map.put(URLDecoder.decode(pair, StandardCharsets.UTF_8), "");
            }
        }
        return map;
    }

    private static int parseIntOr(String val, int fallback) {
        if (val == null || val.isBlank()) return fallback;
        try { return Integer.parseInt(val.trim()); } catch (NumberFormatException e) { return fallback; }
    }

    private static double parseDoubleOr(String val, double fallback) {
        if (val == null || val.isBlank()) return fallback;
        try { return Double.parseDouble(val.trim()); } catch (NumberFormatException e) { return fallback; }
    }

    private static Double parseDoubleNullable(String val) {
        if (val == null || val.isBlank()) return null;
        try { return Double.parseDouble(val.trim()); } catch (NumberFormatException e) { return null; }
    }
}
