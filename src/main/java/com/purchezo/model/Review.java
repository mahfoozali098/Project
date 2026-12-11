package com.purchezo.model;

/**
 * Customer product review.
 */
public class Review {
    private int id;
    private int productId;
    private String authorName;
    private int rating;
    private String comment;
    private String createdAt;

    public Review() {}

    public Review(int id, int productId, String authorName, int rating, String comment, String createdAt) {
        this.id = id;
        this.productId = productId;
        this.authorName = authorName;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }

    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
