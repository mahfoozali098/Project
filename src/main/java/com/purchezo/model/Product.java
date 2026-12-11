package com.purchezo.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a catalog product in the Purchezo store.
 */
public class Product {
    private int id;
    private String sku;
    private String name;
    private String category;
    private double price;
    private double originalPrice;
    private double rating;
    private int reviewsCount;
    private int stock;
    private String badge;
    private String image;
    private String description;
    private List<String> features = new ArrayList<>();
    private boolean featured;

    public Product() {}

    public Product(int id, String sku, String name, String category, double price, double originalPrice,
                   double rating, int reviewsCount, int stock, String badge, String image,
                   String description, List<String> features, boolean featured) {
        this.id = id;
        this.sku = sku;
        this.name = name;
        this.category = category;
        this.price = price;
        this.originalPrice = originalPrice;
        this.rating = rating;
        this.reviewsCount = reviewsCount;
        this.stock = stock;
        this.badge = badge;
        this.image = image;
        this.description = description;
        if (features != null) {
            this.features = new ArrayList<>(features);
        }
        this.featured = featured;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public double getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(double originalPrice) { this.originalPrice = originalPrice; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public int getReviewsCount() { return reviewsCount; }
    public void setReviewsCount(int reviewsCount) { this.reviewsCount = reviewsCount; }

    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }

    public boolean isInStock() { return stock > 0; }

    public String getBadge() { return badge; }
    public void setBadge(String badge) { this.badge = badge; }

    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getFeatures() { return features; }
    public void setFeatures(List<String> features) {
        this.features = features != null ? new ArrayList<>(features) : new ArrayList<>();
    }

    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
}
