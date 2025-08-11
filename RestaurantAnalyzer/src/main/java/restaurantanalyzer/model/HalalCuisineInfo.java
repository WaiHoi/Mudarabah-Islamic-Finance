package restaurantanalyzer.model;

/**
 * Immutable class containing information about halal status and cuisine type of a restaurant.
 * Provides analysis results including halal certification, pork serving status,
 * cuisine type, and confidence level of the assessment.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
public class HalalCuisineInfo {

    /**
     * Indicates whether the restaurant is halal-certified or halal-friendly.
     */
    private final boolean isHalal;

    /**
     * Indicates whether the restaurant serves pork dishes.
     */
    private final boolean servesPork;

    /**
     * Type of cuisine served at the restaurant.
     */
    private final String cuisine;

    /**
     * Detailed explanation of the halal analysis.
     */
    private final String explanation;

    /**
     * Confidence level of the analysis (HIGH, MEDIUM, LOW).
     */
    private final String confidence;

    /**
     * Constructor with default medium confidence level.
     *
     * @param isHalal Whether the restaurant is halal
     * @param servesPork Whether the restaurant serves pork
     * @param cuisine Type of cuisine
     * @param explanation Detailed explanation of the analysis
     */
    public HalalCuisineInfo(boolean isHalal, boolean servesPork, String cuisine, String explanation) {
        this.isHalal = isHalal;
        this.servesPork = servesPork;
        this.cuisine = cuisine;
        this.explanation = explanation;
        this.confidence = "MEDIUM";
    }

    /**
     * Constructor with specified confidence level.
     *
     * @param isHalal Whether the restaurant is halal
     * @param servesPork Whether the restaurant serves pork
     * @param cuisine Type of cuisine
     * @param explanation Detailed explanation of the analysis
     * @param confidence Confidence level of the analysis
     */
    public HalalCuisineInfo(boolean isHalal, boolean servesPork, String cuisine, String explanation, String confidence) {
        this.isHalal = isHalal;
        this.servesPork = servesPork;
        this.cuisine = cuisine;
        this.explanation = explanation;
        this.confidence = confidence;
    }

    /**
     * Checks if the restaurant is halal.
     *
     * @return true if the restaurant is halal, false otherwise
     */
    public boolean isHalal() { return isHalal; }

    /**
     * Checks if the restaurant serves pork.
     *
     * @return true if the restaurant serves pork, false otherwise
     */
    public boolean servesPork() { return servesPork; }

    /**
     * Gets the cuisine type.
     *
     * @return The type of cuisine served
     */
    public String getCuisine() { return cuisine; }

    /**
     * Gets the analysis explanation.
     *
     * @return Detailed explanation of the halal analysis
     */
    public String getExplanation() { return explanation; }

    /**
     * Gets the confidence level.
     *
     * @return The confidence level of the analysis
     */
    public String getConfidence() { return confidence; }
}