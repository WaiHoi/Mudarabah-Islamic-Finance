package restaurantanalyzer.model;

/**
 * Represents a customer review for a restaurant.
 * Contains review text, rating, author information, and timestamp.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
public class Review {

    /**
     * The text content of the review.
     */
    private String text;

    /**
     * Numeric rating given by the reviewer (typically 1-5).
     */
    private int rating;

    /**
     * Name of the review author.
     */
    private String author;

    /**
     * Timestamp or relative time when the review was posted.
     */
    private String time;

    /**
     * Default constructor for Review.
     */
    public Review() {}

    /**
     * Constructor with basic review information.
     *
     * @param text The review text
     * @param rating The numeric rating
     */
    public Review(String text, int rating) {
        this.text = text;
        this.rating = rating;
    }

    /**
     * Constructor with complete review information.
     *
     * @param text The review text
     * @param rating The numeric rating
     * @param author The author's name
     * @param time The review timestamp
     */
    public Review(String text, int rating, String author, String time) {
        this.text = text;
        this.rating = rating;
        this.author = author;
        this.time = time;
    }

    /**
     * Gets the review text.
     *
     * @return The text content of the review
     */
    public String getText() { return text; }

    /**
     * Sets the review text.
     *
     * @param text The review text to set
     */
    public void setText(String text) { this.text = text; }

    /**
     * Gets the review rating.
     *
     * @return The numeric rating
     */
    public int getRating() { return rating; }

    /**
     * Sets the review rating.
     *
     * @param rating The rating to set
     */
    public void setRating(int rating) { this.rating = rating; }

    /**
     * Gets the review author.
     *
     * @return The author's name
     */
    public String getAuthor() { return author; }

    /**
     * Sets the review author.
     *
     * @param author The author's name to set
     */
    public void setAuthor(String author) { this.author = author; }

    /**
     * Gets the review time.
     *
     * @return The timestamp or relative time
     */
    public String getTime() { return time; }

    /**
     * Sets the review time.
     *
     * @param time The timestamp to set
     */
    public void setTime(String time) { this.time = time; }

    /**
     * Returns a string representation of the review.
     *
     * @return String containing review details
     */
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