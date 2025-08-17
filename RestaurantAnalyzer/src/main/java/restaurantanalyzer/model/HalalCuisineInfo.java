package restaurantanalyzer.model;

// Immutable class containing information about halal status and cuisine type of a restaurant
public class HalalCuisineInfo {

    // Indicates whether the restaurant is halal-certified or halal-friendly
    private final boolean isHalal;

    // Indicates whether the restaurant serves pork dishes
    private final boolean servesPork;

    // Type of cuisine served at the restaurant
    private final String cuisine;

    // Detailed explanation of the halal analysis
    private final String explanation;

    // Confidence level of the analysis (HIGH, MEDIUM, LOW)
    private final String confidence;

    // Constructor with default medium confidence level
    public HalalCuisineInfo(boolean isHalal, boolean servesPork, String cuisine, String explanation) {
        this.isHalal = isHalal;
        this.servesPork = servesPork;
        this.cuisine = cuisine;
        this.explanation = explanation;
        this.confidence = "MEDIUM";
    }

    // Constructor with specified confidence level
    public HalalCuisineInfo(boolean isHalal, boolean servesPork, String cuisine, String explanation, String confidence) {
        this.isHalal = isHalal;
        this.servesPork = servesPork;
        this.cuisine = cuisine;
        this.explanation = explanation;
        this.confidence = confidence;
    }

    // Checks if the restaurant is halal
    public boolean isHalal() { return isHalal; }

    // Checks if the restaurant serves pork
    public boolean servesPork() { return servesPork; }

    // Gets the cuisine type
    public String getCuisine() { return cuisine; }

    // Gets the analysis explanation
    public String getExplanation() { return explanation; }

    // Gets the confidence level
    public String getConfidence() { return confidence; }
}