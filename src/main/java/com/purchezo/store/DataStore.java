package com.purchezo.store;

import com.purchezo.model.*;
import com.purchezo.util.JsonCodec;
import com.purchezo.util.SecurityUtil;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe JSON-backed repository for all Purchezo store data.
 */
public class DataStore {

    private static final double FREE_SHIPPING_THRESHOLD = 100.0;
    private static final double STANDARD_SHIPPING_FEE = 7.99;
    private static final double TAX_RATE = 0.08;

    private static volatile DataStore instance;

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final Path dbPath;

    private final Map<Integer, Product> products = new LinkedHashMap<>();
    private final Map<String, Coupon> coupons = new LinkedHashMap<>();
    private final Map<Integer, User> usersById = new LinkedHashMap<>();
    private final Map<String, User> usersByEmail = new LinkedHashMap<>();
    private final Map<String, Order> orders = new LinkedHashMap<>();
    private final List<Review> reviews = new ArrayList<>();
    private final List<ContactMessage> contactMessages = new ArrayList<>();

    private int nextProductId = 31;
    private int nextUserId = 3;
    private int nextReviewId = 10;
    private int nextOrderSeq = 1003;
    private int nextMessageId = 1;

    private DataStore(Path dbPath) {
        this.dbPath = dbPath;
        loadOrSeed();
    }

    public static DataStore getInstance() {
        if (instance == null) {
            synchronized (DataStore.class) {
                if (instance == null) {
                    instance = new DataStore(Path.of("data", "purchezo_db.json"));
                }
            }
        }
        return instance;
    }

    void putSeedProduct(Product p) {
        products.put(p.getId(), p);
        nextProductId = Math.max(nextProductId, p.getId() + 1);
    }

    void putSeedCoupon(Coupon c) {
        coupons.put(c.getCode().toUpperCase(Locale.ROOT), c);
    }

    void putSeedUser(User u) {
        usersById.put(u.getId(), u);
        usersByEmail.put(u.getEmail().toLowerCase(Locale.ROOT), u);
        nextUserId = Math.max(nextUserId, u.getId() + 1);
    }

    void putSeedReview(Review r) {
        reviews.add(r);
        nextReviewId = Math.max(nextReviewId, r.getId() + 1);
    }

    void putSeedOrder(Order o) {
        orders.put(o.getId(), o);
        if (o.getId() != null && o.getId().startsWith("PRZ-")) {
            try {
                int seq = Integer.parseInt(o.getId().substring(4));
                nextOrderSeq = Math.max(nextOrderSeq, seq + 1);
            } catch (NumberFormatException ignored) {}
        }
    }

    private void loadOrSeed() {
        lock.writeLock().lock();
        try {
            if (Files.exists(dbPath)) {
                String raw = Files.readString(dbPath, StandardCharsets.UTF_8);
                if (!raw.isBlank()) {
                    loadFromJson(raw);
                    return;
                }
            }
            SeedCatalog.populate(this);
            saveInternal();
        } catch (Exception e) {
            System.err.println("[Purchezo] Warning loading DB, re-seeding: " + e.getMessage());
            products.clear();
            coupons.clear();
            usersById.clear();
            usersByEmail.clear();
            orders.clear();
            reviews.clear();
            contactMessages.clear();
            SeedCatalog.populate(this);
            saveInternal();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void saveToFile() {
        lock.writeLock().lock();
        try {
            saveInternal();
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void saveInternal() {
        try {
            Path parent = dbPath.getParent();
            if (parent != null) Files.createDirectories(parent);

            Map<String, Object> root = new LinkedHashMap<>();
            root.put("nextProductId", nextProductId);
            root.put("nextUserId", nextUserId);
            root.put("nextReviewId", nextReviewId);
            root.put("nextOrderSeq", nextOrderSeq);
            root.put("nextMessageId", nextMessageId);

            List<Map<String, Object>> prodList = new ArrayList<>();
            for (Product p : products.values()) prodList.add(productToMap(p));
            root.put("products", prodList);

            List<Map<String, Object>> couponList = new ArrayList<>();
            for (Coupon c : coupons.values()) couponList.add(couponToMap(c));
            root.put("coupons", couponList);

            List<Map<String, Object>> userList = new ArrayList<>();
            for (User u : usersById.values()) userList.add(userToStorageMap(u));
            root.put("users", userList);

            List<Map<String, Object>> orderList = new ArrayList<>();
            for (Order o : orders.values()) orderList.add(orderToMap(o));
            root.put("orders", orderList);

            List<Map<String, Object>> reviewList = new ArrayList<>();
            for (Review r : reviews) reviewList.add(reviewToMap(r));
            root.put("reviews", reviewList);

            List<Map<String, Object>> msgList = new ArrayList<>();
            for (ContactMessage m : contactMessages) msgList.add(contactToMap(m));
            root.put("contactMessages", msgList);

            Files.writeString(dbPath, JsonCodec.stringify(root, true), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[Purchezo] Failed to persist DB: " + e.getMessage());
        }
    }

    private void loadFromJson(String raw) {
        Map<String, Object> root = JsonCodec.parseObject(raw);
        nextProductId = JsonCodec.asInt(root.get("nextProductId"), 31);
        nextUserId = JsonCodec.asInt(root.get("nextUserId"), 3);
        nextReviewId = JsonCodec.asInt(root.get("nextReviewId"), 10);
        nextOrderSeq = JsonCodec.asInt(root.get("nextOrderSeq"), 1003);
        nextMessageId = JsonCodec.asInt(root.get("nextMessageId"), 1);

        for (Object item : JsonCodec.asList(root.get("products"))) {
            Product p = mapToProduct(JsonCodec.asMap(item));
            products.put(p.getId(), p);
        }
        for (Object item : JsonCodec.asList(root.get("coupons"))) {
            Coupon c = mapToCoupon(JsonCodec.asMap(item));
            coupons.put(c.getCode().toUpperCase(Locale.ROOT), c);
        }
        for (Object item : JsonCodec.asList(root.get("users"))) {
            User u = mapToUser(JsonCodec.asMap(item));
            usersById.put(u.getId(), u);
            usersByEmail.put(u.getEmail().toLowerCase(Locale.ROOT), u);
        }
        for (Object item : JsonCodec.asList(root.get("orders"))) {
            Order o = mapToOrder(JsonCodec.asMap(item));
            orders.put(o.getId(), o);
        }
        for (Object item : JsonCodec.asList(root.get("reviews"))) {
            reviews.add(mapToReview(JsonCodec.asMap(item)));
        }
        for (Object item : JsonCodec.asList(root.get("contactMessages"))) {
            contactMessages.add(mapToContact(JsonCodec.asMap(item)));
        }
    }

    // ==================== PRODUCTS ====================

    public List<Product> queryProducts(String category, String search, String sort,
                                       Double minPrice, Double maxPrice, Boolean inStockOnly, Boolean featuredOnly) {
        lock.readLock().lock();
        try {
            List<Product> result = new ArrayList<>();
            String catFilter = category == null ? "" : category.trim();
            String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

            for (Product p : products.values()) {
                if (!catFilter.isEmpty() && !"All".equalsIgnoreCase(catFilter)
                        && !p.getCategory().equalsIgnoreCase(catFilter)) {
                    continue;
                }
                if (Boolean.TRUE.equals(inStockOnly) && !p.isInStock()) continue;
                if (Boolean.TRUE.equals(featuredOnly) && !p.isFeatured()) continue;
                if (minPrice != null && p.getPrice() < minPrice) continue;
                if (maxPrice != null && p.getPrice() > maxPrice) continue;
                if (!q.isEmpty()) {
                    boolean matches = p.getName().toLowerCase(Locale.ROOT).contains(q)
                            || p.getCategory().toLowerCase(Locale.ROOT).contains(q)
                            || p.getDescription().toLowerCase(Locale.ROOT).contains(q)
                            || p.getSku().toLowerCase(Locale.ROOT).contains(q);
                    if (!matches) continue;
                }
                result.add(p);
            }

            String s = sort == null ? "featured" : sort.trim().toLowerCase(Locale.ROOT);
            switch (s) {
                case "price-asc" -> result.sort(Comparator.comparingDouble(Product::getPrice));
                case "price-desc" -> result.sort(Comparator.comparingDouble(Product::getPrice).reversed());
                case "rating" -> result.sort(Comparator.comparingDouble(Product::getRating).reversed()
                        .thenComparingInt(Product::getReviewsCount).reversed());
                case "newest" -> result.sort(Comparator.comparingInt(Product::getId).reversed());
                default -> result.sort(Comparator.comparing(Product::isFeatured).reversed()
                        .thenComparingInt(Product::getId));
            }
            return result;
        } finally {
            lock.readLock().unlock();
        }
    }

    public Product getProduct(int id) {
        lock.readLock().lock();
        try {
            return products.get(id);
        } finally {
            lock.readLock().unlock();
        }
    }

    public Product createProduct(Map<String, Object> body) {
        lock.writeLock().lock();
        try {
            int id = nextProductId++;
            String name = JsonCodec.asString(body.get("name"), "").trim();
            if (name.isEmpty()) throw new IllegalArgumentException("Product name is required");

            String category = JsonCodec.asString(body.get("category"), "Electronics").trim();
            double price = JsonCodec.asDouble(body.get("price"), 0.0);
            if (price <= 0) throw new IllegalArgumentException("Price must be positive");
            double originalPrice = JsonCodec.asDouble(body.get("originalPrice"), price);
            int stock = Math.max(0, JsonCodec.asInt(body.get("stock"), 15));
            String sku = JsonCodec.asString(body.get("sku"), "PRZ-CUSTOM-" + id).trim();
            String badge = JsonCodec.asString(body.get("badge"), "New").trim();
            String image = JsonCodec.asString(body.get("image"),
                    "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=700&auto=format&fit=crop&q=80").trim();
            String description = JsonCodec.asString(body.get("description"), "Curated Purchezo essential.").trim();
            List<String> features = JsonCodec.asStringList(body.get("features"));
            boolean featured = JsonCodec.asBool(body.get("featured"), false);

            Product p = new Product(id, sku, name, category, round2(price), round2(originalPrice),
                    5.0, 0, stock, badge, image, description, features, featured);
            products.put(id, p);
            saveInternal();
            return p;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public Product updateProduct(int id, Map<String, Object> body) {
        lock.writeLock().lock();
        try {
            Product p = products.get(id);
            if (p == null) return null;
            if (body.containsKey("name")) p.setName(JsonCodec.asString(body.get("name"), p.getName()).trim());
            if (body.containsKey("category")) p.setCategory(JsonCodec.asString(body.get("category"), p.getCategory()).trim());
            if (body.containsKey("price")) p.setPrice(round2(JsonCodec.asDouble(body.get("price"), p.getPrice())));
            if (body.containsKey("originalPrice")) p.setOriginalPrice(round2(JsonCodec.asDouble(body.get("originalPrice"), p.getOriginalPrice())));
            if (body.containsKey("stock")) p.setStock(Math.max(0, JsonCodec.asInt(body.get("stock"), p.getStock())));
            if (body.containsKey("badge")) p.setBadge(JsonCodec.asString(body.get("badge"), p.getBadge()).trim());
            if (body.containsKey("image")) p.setImage(JsonCodec.asString(body.get("image"), p.getImage()).trim());
            if (body.containsKey("description")) p.setDescription(JsonCodec.asString(body.get("description"), p.getDescription()).trim());
            if (body.containsKey("features")) p.setFeatures(JsonCodec.asStringList(body.get("features")));
            if (body.containsKey("featured")) p.setFeatured(JsonCodec.asBool(body.get("featured"), p.isFeatured()));
            saveInternal();
            return p;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public boolean deleteProduct(int id) {
        lock.writeLock().lock();
        try {
            Product removed = products.remove(id);
            if (removed != null) {
                saveInternal();
                return true;
            }
            return false;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public List<Map<String, Object>> getCategorySummaries() {
        lock.readLock().lock();
        try {
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (Product p : products.values()) {
                counts.merge(p.getCategory(), 1, Integer::sum);
            }
            List<Map<String, Object>> out = new ArrayList<>();
            for (Map.Entry<String, Integer> e : counts.entrySet()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("name", e.getKey());
                m.put("count", e.getValue());
                out.add(m);
            }
            return out;
        } finally {
            lock.readLock().unlock();
        }
    }

    // ==================== REVIEWS ====================

    public List<Review> getReviewsForProduct(int productId) {
        lock.readLock().lock();
        try {
            List<Review> out = new ArrayList<>();
            for (Review r : reviews) {
                if (r.getProductId() == productId) out.add(r);
            }
            out.sort(Comparator.comparingInt(Review::getId).reversed());
            return out;
        } finally {
            lock.readLock().unlock();
        }
    }

    public Review addReview(int productId, String authorName, int rating, String comment) {
        lock.writeLock().lock();
        try {
            Product p = products.get(productId);
            if (p == null) throw new IllegalArgumentException("Product not found");
            if (rating < 1 || rating > 5) throw new IllegalArgumentException("Rating must be between 1 and 5");
            String cleanAuthor = (authorName == null || authorName.isBlank()) ? "Verified Buyer" : authorName.trim();
            String cleanComment = comment == null ? "" : comment.trim();
            if (cleanComment.isEmpty()) throw new IllegalArgumentException("Review comment cannot be empty");

            Review r = new Review(nextReviewId++, productId, cleanAuthor, rating, cleanComment, Instant.now().toString());
            reviews.add(r);

            // Recompute product rating & count from persisted reviews
            int count = 0;
            double sum = 0;
            for (Review rev : reviews) {
                if (rev.getProductId() == productId) {
                    count++;
                    sum += rev.getRating();
                }
            }
            p.setReviewsCount(count);
            p.setRating(count > 0 ? Math.round((sum / count) * 10.0) / 10.0 : 5.0);
            saveInternal();
            return r;
        } finally {
            lock.writeLock().unlock();
        }
    }

    // ==================== COUPONS & CART QUOTE ====================

    public Map<String, Object> validateCoupon(String code, double subtotal) {
        lock.readLock().lock();
        try {
            Map<String, Object> res = new LinkedHashMap<>();
            if (code == null || code.isBlank()) {
                res.put("valid", false);
                res.put("message", "Enter a coupon code.");
                return res;
            }
            Coupon c = coupons.get(code.trim().toUpperCase(Locale.ROOT));
            if (c == null || !c.isActive()) {
                res.put("valid", false);
                res.put("message", "Invalid or expired coupon code.");
                return res;
            }
            if (subtotal < c.getMinOrder()) {
                res.put("valid", false);
                res.put("message", String.format("Minimum order of $%.2f required for %s.", c.getMinOrder(), c.getCode()));
                return res;
            }
            res.put("valid", true);
            res.put("code", c.getCode());
            res.put("discountPercent", c.getDiscountPercent());
            res.put("description", c.getDescription());
            res.put("message", String.format("%s applied (%.0f%% off)!", c.getCode(), c.getDiscountPercent()));
            return res;
        } finally {
            lock.readLock().unlock();
        }
    }

    public Map<String, Object> calculateQuote(List<Object> rawItems, String couponCode) {
        lock.readLock().lock();
        try {
            return computeQuoteInternal(rawItems, couponCode);
        } finally {
            lock.readLock().unlock();
        }
    }

    private Map<String, Object> computeQuoteInternal(List<Object> rawItems, String couponCode) {
        List<OrderItem> resolvedItems = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        double subtotal = 0.0;

        for (Object obj : rawItems) {
            Map<String, Object> row = JsonCodec.asMap(obj);
            int pid = JsonCodec.asInt(row.get("productId"), -1);
            int qty = Math.max(1, JsonCodec.asInt(row.get("quantity"), 1));
            Product p = products.get(pid);
            if (p == null) {
                warnings.add("Product #" + pid + " no longer exists.");
                continue;
            }
            if (p.getStock() <= 0) {
                warnings.add(p.getName() + " is currently out of stock.");
                continue;
            }
            int cappedQty = Math.min(qty, p.getStock());
            if (cappedQty < qty) {
                warnings.add("Only " + p.getStock() + " left for " + p.getName() + ".");
            }
            OrderItem item = new OrderItem(p.getId(), p.getName(), p.getPrice(), cappedQty, p.getImage());
            resolvedItems.add(item);
            subtotal += item.getLineTotal();
        }

        subtotal = round2(subtotal);
        double discount = 0.0;
        String appliedCode = "";
        String couponMsg = "";

        if (couponCode != null && !couponCode.isBlank() && subtotal > 0) {
            Coupon c = coupons.get(couponCode.trim().toUpperCase(Locale.ROOT));
            if (c != null && c.isActive() && subtotal >= c.getMinOrder()) {
                discount = round2(subtotal * (c.getDiscountPercent() / 100.0));
                appliedCode = c.getCode();
                couponMsg = String.format("%s applied (-$%.2f)", c.getCode(), discount);
            } else if (c != null && subtotal < c.getMinOrder()) {
                couponMsg = String.format("Add $%.2f more to unlock %s", c.getMinOrder() - subtotal, c.getCode());
            } else {
                couponMsg = "Coupon not recognized";
            }
        }

        double discountedSubtotal = Math.max(0.0, round2(subtotal - discount));
        double shipping = (discountedSubtotal == 0.0 || discountedSubtotal >= FREE_SHIPPING_THRESHOLD) ? 0.0 : STANDARD_SHIPPING_FEE;
        double tax = round2(discountedSubtotal * TAX_RATE);
        double total = round2(discountedSubtotal + shipping + tax);

        Map<String, Object> quote = new LinkedHashMap<>();
        List<Map<String, Object>> itemMaps = new ArrayList<>();
        for (OrderItem oi : resolvedItems) itemMaps.add(orderItemToMap(oi));

        quote.put("items", itemMaps);
        quote.put("subtotal", subtotal);
        quote.put("discount", discount);
        quote.put("appliedCoupon", appliedCode);
        quote.put("couponMessage", couponMsg);
        quote.put("shippingFee", shipping);
        quote.put("freeShippingThreshold", FREE_SHIPPING_THRESHOLD);
        quote.put("tax", tax);
        quote.put("total", total);
        quote.put("warnings", warnings);
        return quote;
    }

    // ==================== ORDERS ====================

    public Order placeOrder(Map<String, Object> body) {
        lock.writeLock().lock();
        try {
            String customerName = JsonCodec.asString(body.get("customerName"), "").trim();
            String email = JsonCodec.asString(body.get("email"), "").trim();
            String phone = JsonCodec.asString(body.get("phone"), "").trim();
            String address = JsonCodec.asString(body.get("address"), "").trim();
            String city = JsonCodec.asString(body.get("city"), "").trim();
            String postalCode = JsonCodec.asString(body.get("postalCode"), "").trim();
            String country = JsonCodec.asString(body.get("country"), "United States").trim();
            String paymentMethod = JsonCodec.asString(body.get("paymentMethod"), "Credit Card").trim();
            String couponCode = JsonCodec.asString(body.get("couponCode"), "").trim();

            if (customerName.isEmpty() || email.isEmpty() || address.isEmpty() || city.isEmpty()) {
                throw new IllegalArgumentException("Name, email, street address, and city are required.");
            }

            List<Object> rawItems = JsonCodec.asList(body.get("items"));
            if (rawItems.isEmpty()) {
                throw new IllegalArgumentException("Your cart is empty.");
            }

            // Validate stock strictly before deducting
            List<OrderItem> verifiedItems = new ArrayList<>();
            double subtotal = 0.0;
            for (Object obj : rawItems) {
                Map<String, Object> row = JsonCodec.asMap(obj);
                int pid = JsonCodec.asInt(row.get("productId"), -1);
                int qty = JsonCodec.asInt(row.get("quantity"), 0);
                if (qty <= 0) throw new IllegalArgumentException("Item quantity must be at least 1.");
                Product p = products.get(pid);
                if (p == null) throw new IllegalArgumentException("Product #" + pid + " not found.");
                if (p.getStock() < qty) {
                    throw new IllegalArgumentException("Insufficient stock for " + p.getName() + " (available: " + p.getStock() + ").");
                }
                OrderItem oi = new OrderItem(p.getId(), p.getName(), p.getPrice(), qty, p.getImage());
                verifiedItems.add(oi);
                subtotal += oi.getLineTotal();
            }

            // Deduct inventory
            for (OrderItem oi : verifiedItems) {
                Product p = products.get(oi.getProductId());
                p.setStock(p.getStock() - oi.getQuantity());
            }

            subtotal = round2(subtotal);
            double discount = 0.0;
            String appliedCoupon = "";
            if (!couponCode.isBlank()) {
                Coupon c = coupons.get(couponCode.toUpperCase(Locale.ROOT));
                if (c != null && c.isActive() && subtotal >= c.getMinOrder()) {
                    discount = round2(subtotal * (c.getDiscountPercent() / 100.0));
                    appliedCoupon = c.getCode();
                }
            }

            double discounted = Math.max(0.0, round2(subtotal - discount));
            double shipping = discounted >= FREE_SHIPPING_THRESHOLD ? 0.0 : STANDARD_SHIPPING_FEE;
            double tax = round2(discounted * TAX_RATE);
            double total = round2(discounted + shipping + tax);

            Order order = new Order();
            order.setId("PRZ-" + (nextOrderSeq++));
            order.setCustomerName(customerName);
            order.setEmail(email);
            order.setPhone(phone);
            order.setAddress(address);
            order.setCity(city);
            order.setPostalCode(postalCode);
            order.setCountry(country);
            order.setPaymentMethod(paymentMethod);
            order.setItems(verifiedItems);
            order.setSubtotal(subtotal);
            order.setDiscount(discount);
            order.setShippingFee(shipping);
            order.setTax(tax);
            order.setTotal(total);
            order.setCouponCode(appliedCoupon);
            order.setStatus("CONFIRMED");
            order.setCreatedAt(Instant.now().toString());

            orders.put(order.getId(), order);
            saveInternal();
            return order;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public List<Order> getOrders(String emailFilter) {
        lock.readLock().lock();
        try {
            List<Order> out = new ArrayList<>();
            for (Order o : orders.values()) {
                if (emailFilter == null || emailFilter.isBlank()
                        || o.getEmail().equalsIgnoreCase(emailFilter.trim())) {
                    out.add(o);
                }
            }
            out.sort((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));
            return out;
        } finally {
            lock.readLock().unlock();
        }
    }

    public Order getOrder(String id) {
        lock.readLock().lock();
        try {
            if (id == null) return null;
            return orders.get(id.trim().toUpperCase(Locale.ROOT));
        } finally {
            lock.readLock().unlock();
        }
    }

    public Order updateOrderStatus(String id, String status) {
        lock.writeLock().lock();
        try {
            Order o = orders.get(id.trim().toUpperCase(Locale.ROOT));
            if (o == null) return null;
            List<String> allowed = List.of("CONFIRMED", "PROCESSING", "SHIPPED", "DELIVERED", "CANCELLED");
            String norm = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
            if (!allowed.contains(norm)) {
                throw new IllegalArgumentException("Invalid status. Allowed: " + allowed);
            }
            o.setStatus(norm);
            saveInternal();
            return o;
        } finally {
            lock.writeLock().unlock();
        }
    }

    // ==================== USERS & AUTH ====================

    public User registerUser(String name, String email, String password) {
        lock.writeLock().lock();
        try {
            if (name == null || name.isBlank()) throw new IllegalArgumentException("Name is required.");
            if (email == null || !email.contains("@")) throw new IllegalArgumentException("Valid email is required.");
            if (password == null || password.length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters.");

            String key = email.trim().toLowerCase(Locale.ROOT);
            if (usersByEmail.containsKey(key)) {
                throw new IllegalArgumentException("An account with this email already exists.");
            }
            String salt = SecurityUtil.generateSalt();
            String hash = SecurityUtil.hashPassword(password, salt);
            User u = new User(nextUserId++, name.trim(), key, salt, hash, "CUSTOMER", Instant.now().toString());
            usersById.put(u.getId(), u);
            usersByEmail.put(key, u);
            saveInternal();
            return u;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public User authenticateUser(String email, String password) {
        lock.readLock().lock();
        try {
            if (email == null || password == null) return null;
            User u = usersByEmail.get(email.trim().toLowerCase(Locale.ROOT));
            if (u == null) return null;
            if (!SecurityUtil.verifyPassword(password, u.getPasswordSalt(), u.getPasswordHash())) {
                return null;
            }
            return u;
        } finally {
            lock.readLock().unlock();
        }
    }

    // ==================== CONTACT MESSAGES ====================

    public ContactMessage addContactMessage(String name, String email, String subject, String message) {
        lock.writeLock().lock();
        try {
            if (name == null || name.isBlank() || email == null || email.isBlank() || message == null || message.isBlank()) {
                throw new IllegalArgumentException("Name, email, and message are required.");
            }
            ContactMessage msg = new ContactMessage(
                    nextMessageId++,
                    name.trim(),
                    email.trim(),
                    (subject == null || subject.isBlank()) ? "General Inquiry" : subject.trim(),
                    message.trim(),
                    Instant.now().toString()
            );
            contactMessages.add(msg);
            saveInternal();
            return msg;
        } finally {
            lock.writeLock().unlock();
        }
    }

    // ==================== ADMIN DASHBOARD ====================

    public Map<String, Object> getDashboardStats() {
        lock.readLock().lock();
        try {
            double totalRevenue = 0.0;
            int activeOrders = 0;
            for (Order o : orders.values()) {
                if (!"CANCELLED".equalsIgnoreCase(o.getStatus())) {
                    totalRevenue += o.getTotal();
                }
                if (!"DELIVERED".equalsIgnoreCase(o.getStatus()) && !"CANCELLED".equalsIgnoreCase(o.getStatus())) {
                    activeOrders++;
                }
            }
            int lowStockCount = 0;
            List<Map<String, Object>> lowStockItems = new ArrayList<>();
            for (Product p : products.values()) {
                if (p.getStock() <= 15) {
                    lowStockCount++;
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", p.getId());
                    item.put("name", p.getName());
                    item.put("sku", p.getSku());
                    item.put("stock", p.getStock());
                    lowStockItems.add(item);
                }
            }

            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("totalRevenue", round2(totalRevenue));
            stats.put("totalOrders", orders.size());
            stats.put("activeOrders", activeOrders);
            stats.put("totalProducts", products.size());
            stats.put("totalCustomers", usersById.size());
            stats.put("totalReviews", reviews.size());
            stats.put("totalMessages", contactMessages.size());
            stats.put("lowStockCount", lowStockCount);
            stats.put("lowStockItems", lowStockItems);
            stats.put("categories", getCategorySummaries());
            stats.put("dbFile", new File(dbPath.toString()).getAbsolutePath());
            return stats;
        } finally {
            lock.readLock().unlock();
        }
    }

    // ==================== MAPPING HELPERS ====================

    public static Map<String, Object> productToMap(Product p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("sku", p.getSku());
        m.put("name", p.getName());
        m.put("category", p.getCategory());
        m.put("price", p.getPrice());
        m.put("originalPrice", p.getOriginalPrice());
        m.put("rating", p.getRating());
        m.put("reviewsCount", p.getReviewsCount());
        m.put("stock", p.getStock());
        m.put("inStock", p.isInStock());
        m.put("badge", p.getBadge());
        m.put("image", p.getImage());
        m.put("description", p.getDescription());
        m.put("features", p.getFeatures());
        m.put("featured", p.isFeatured());
        return m;
    }

    private static Product mapToProduct(Map<String, Object> m) {
        return new Product(
                JsonCodec.asInt(m.get("id"), 0),
                JsonCodec.asString(m.get("sku"), ""),
                JsonCodec.asString(m.get("name"), ""),
                JsonCodec.asString(m.get("category"), "Electronics"),
                JsonCodec.asDouble(m.get("price"), 0.0),
                JsonCodec.asDouble(m.get("originalPrice"), 0.0),
                JsonCodec.asDouble(m.get("rating"), 4.8),
                JsonCodec.asInt(m.get("reviewsCount"), 0),
                JsonCodec.asInt(m.get("stock"), 0),
                JsonCodec.asString(m.get("badge"), ""),
                JsonCodec.asString(m.get("image"), ""),
                JsonCodec.asString(m.get("description"), ""),
                JsonCodec.asStringList(m.get("features")),
                JsonCodec.asBool(m.get("featured"), false)
        );
    }

    public static Map<String, Object> couponToMap(Coupon c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", c.getCode());
        m.put("discountPercent", c.getDiscountPercent());
        m.put("minOrder", c.getMinOrder());
        m.put("active", c.isActive());
        m.put("description", c.getDescription());
        return m;
    }

    private static Coupon mapToCoupon(Map<String, Object> m) {
        return new Coupon(
                JsonCodec.asString(m.get("code"), ""),
                JsonCodec.asDouble(m.get("discountPercent"), 0.0),
                JsonCodec.asDouble(m.get("minOrder"), 0.0),
                JsonCodec.asBool(m.get("active"), true),
                JsonCodec.asString(m.get("description"), "")
        );
    }

    private static Map<String, Object> userToStorageMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("name", u.getName());
        m.put("email", u.getEmail());
        m.put("passwordSalt", u.getPasswordSalt());
        m.put("passwordHash", u.getPasswordHash());
        m.put("role", u.getRole());
        m.put("createdAt", u.getCreatedAt());
        return m;
    }

    public static Map<String, Object> userToPublicMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("name", u.getName());
        m.put("email", u.getEmail());
        m.put("role", u.getRole());
        m.put("createdAt", u.getCreatedAt());
        return m;
    }

    private static User mapToUser(Map<String, Object> m) {
        return new User(
                JsonCodec.asInt(m.get("id"), 0),
                JsonCodec.asString(m.get("name"), ""),
                JsonCodec.asString(m.get("email"), ""),
                JsonCodec.asString(m.get("passwordSalt"), ""),
                JsonCodec.asString(m.get("passwordHash"), ""),
                JsonCodec.asString(m.get("role"), "CUSTOMER"),
                JsonCodec.asString(m.get("createdAt"), "")
        );
    }

    public static Map<String, Object> orderToMap(Order o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("customerName", o.getCustomerName());
        m.put("email", o.getEmail());
        m.put("phone", o.getPhone());
        m.put("address", o.getAddress());
        m.put("city", o.getCity());
        m.put("postalCode", o.getPostalCode());
        m.put("country", o.getCountry());
        m.put("paymentMethod", o.getPaymentMethod());
        List<Map<String, Object>> itemList = new ArrayList<>();
        for (OrderItem oi : o.getItems()) itemList.add(orderItemToMap(oi));
        m.put("items", itemList);
        m.put("subtotal", o.getSubtotal());
        m.put("discount", o.getDiscount());
        m.put("shippingFee", o.getShippingFee());
        m.put("tax", o.getTax());
        m.put("total", o.getTotal());
        m.put("couponCode", o.getCouponCode());
        m.put("status", o.getStatus());
        m.put("createdAt", o.getCreatedAt());
        return m;
    }

    private static Order mapToOrder(Map<String, Object> m) {
        Order o = new Order();
        o.setId(JsonCodec.asString(m.get("id"), ""));
        o.setCustomerName(JsonCodec.asString(m.get("customerName"), ""));
        o.setEmail(JsonCodec.asString(m.get("email"), ""));
        o.setPhone(JsonCodec.asString(m.get("phone"), ""));
        o.setAddress(JsonCodec.asString(m.get("address"), ""));
        o.setCity(JsonCodec.asString(m.get("city"), ""));
        o.setPostalCode(JsonCodec.asString(m.get("postalCode"), ""));
        o.setCountry(JsonCodec.asString(m.get("country"), "United States"));
        o.setPaymentMethod(JsonCodec.asString(m.get("paymentMethod"), "Credit Card"));
        List<OrderItem> items = new ArrayList<>();
        for (Object obj : JsonCodec.asList(m.get("items"))) {
            Map<String, Object> im = JsonCodec.asMap(obj);
            items.add(new OrderItem(
                    JsonCodec.asInt(im.get("productId"), 0),
                    JsonCodec.asString(im.get("productName"), ""),
                    JsonCodec.asDouble(im.get("unitPrice"), 0.0),
                    JsonCodec.asInt(im.get("quantity"), 1),
                    JsonCodec.asString(im.get("image"), "")
            ));
        }
        o.setItems(items);
        o.setSubtotal(JsonCodec.asDouble(m.get("subtotal"), 0.0));
        o.setDiscount(JsonCodec.asDouble(m.get("discount"), 0.0));
        o.setShippingFee(JsonCodec.asDouble(m.get("shippingFee"), 0.0));
        o.setTax(JsonCodec.asDouble(m.get("tax"), 0.0));
        o.setTotal(JsonCodec.asDouble(m.get("total"), 0.0));
        o.setCouponCode(JsonCodec.asString(m.get("couponCode"), ""));
        o.setStatus(JsonCodec.asString(m.get("status"), "CONFIRMED"));
        o.setCreatedAt(JsonCodec.asString(m.get("createdAt"), ""));
        return o;
    }

    public static Map<String, Object> orderItemToMap(OrderItem oi) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("productId", oi.getProductId());
        m.put("productName", oi.getProductName());
        m.put("unitPrice", oi.getUnitPrice());
        m.put("quantity", oi.getQuantity());
        m.put("lineTotal", oi.getLineTotal());
        m.put("image", oi.getImage());
        return m;
    }

    public static Map<String, Object> reviewToMap(Review r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("productId", r.getProductId());
        m.put("authorName", r.getAuthorName());
        m.put("rating", r.getRating());
        m.put("comment", r.getComment());
        m.put("createdAt", r.getCreatedAt());
        return m;
    }

    private static Review mapToReview(Map<String, Object> m) {
        return new Review(
                JsonCodec.asInt(m.get("id"), 0),
                JsonCodec.asInt(m.get("productId"), 0),
                JsonCodec.asString(m.get("authorName"), "Anonymous"),
                JsonCodec.asInt(m.get("rating"), 5),
                JsonCodec.asString(m.get("comment"), ""),
                JsonCodec.asString(m.get("createdAt"), "")
        );
    }

    public static Map<String, Object> contactToMap(ContactMessage msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", msg.getId());
        m.put("name", msg.getName());
        m.put("email", msg.getEmail());
        m.put("subject", msg.getSubject());
        m.put("message", msg.getMessage());
        m.put("createdAt", msg.getCreatedAt());
        return m;
    }

    private static ContactMessage mapToContact(Map<String, Object> m) {
        return new ContactMessage(
                JsonCodec.asInt(m.get("id"), 0),
                JsonCodec.asString(m.get("name"), ""),
                JsonCodec.asString(m.get("email"), ""),
                JsonCodec.asString(m.get("subject"), ""),
                JsonCodec.asString(m.get("message"), ""),
                JsonCodec.asString(m.get("createdAt"), "")
        );
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
