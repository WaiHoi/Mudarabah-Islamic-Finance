package restaurantanalyzer.model;

// Represents a customer review for a restaurant
public class Review {

    // The text content of the review
    private String text;

    // Numeric rating given by the reviewer (typically 1-5)
    private int rating;

    // Name of the review author
    private String author;

    // Timestamp or relative time when the review was posted
    private String time;

    // Default constructor
    public Review() {}

    // Constructor with basic review information
    public Review(String text, int rating) {
        this.text = text;
        this.rating = rating;
    }

    // Constructor with complete review information
    public Review(String text, int rating, String author, String time) {
        this.text = text;
        this.rating = rating;
        this.author = author;
        this.time = time;
    }

    // Gets the review text
    public String getText() { return text; }

    // Sets the review text
    public void setText(String text) { this.text = text; }

    // Gets the review rating
    public int getRating() { return rating; }

    // Sets the review rating
    public void setRating(int rating) { this.rating = rating; }

    // Gets the review author
    public String getAuthor() { return author; }

    // Sets the review author
    public void setAuthor(String author) { this.author = author; }

    // Gets the review time
    public String getTime() { return time; }

    // Sets the review time
    public void setTime(String time) { this.time = time; }

    // Returns a string representation of the review
    @Override
    public String toString() {
        return "Review{" +
                "text='" + text + '\'' +
                ", rating=" + rating +
                ", author='" + author + '\'' +
                ", time='" + time + '\'' +
                '}';
    }
}