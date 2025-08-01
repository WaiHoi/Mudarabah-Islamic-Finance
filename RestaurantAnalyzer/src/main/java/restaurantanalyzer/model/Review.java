package restaurantanalyzer.model;

public class Review {
    private String text;
    private int rating;
    private String author;
    private String time;

    public Review() {}

    public Review(String text, int rating) {
        this.text = text;
        this.rating = rating;
    }

    public Review(String text, int rating, String author, String time) {
        this.text = text;
        this.rating = rating;
        this.author = author;
        this.time = time;
    }

    // Getters and Setters
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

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
