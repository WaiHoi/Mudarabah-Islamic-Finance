package restaurantanalyzer.model;

import java.time.LocalDateTime;

/**
 * Represents the complete result of a restaurant analysis operation.
 * Contains information about the analysis success status, restaurant details,
 * halal analysis, and chef evaluation results.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
public class RestaurantAnalysisResult {

    /**
     * Indicates whether the analysis was successful.
     */
    private boolean success;

    /**
     * Message describing the result or any errors encountered.
     */
    private String message;

    /**
     * Timestamp when the analysis was performed.
     */
    private String timestamp;

    /**
     * Detailed information about the restaurant.
     */
    private PlaceDetails restaurantInfo;

    /**
     * Results of the halal cuisine analysis.
     */
    private HalalCuisineInfo halalAnalysis;

    /**
     * Path to any generated report file.
     */
    private String generatedReportPath;

    /**
     * Results of the chef complexity evaluation.
     */
    private ChefEvaluationInfo chefEvaluation;

    /**
     * Default constructor that initializes the timestamp to current time.
     */
    public RestaurantAnalysisResult() {
        this.timestamp = LocalDateTime.now().toString();
    }

    /**
     * Gets the chef evaluation results.
     *
     * @return The chef evaluation information
     */
    public ChefEvaluationInfo getChefEvaluation() {
        return chefEvaluation;
    }

    /**
     * Sets the chef evaluation results.
     *
     * @param chefEvaluation The chef evaluation information to set
     */
    public void setChefEvaluation(ChefEvaluationInfo chefEvaluation) {
        this.chefEvaluation = chefEvaluation;
    }

    /**
     * Checks if the analysis was successful.
     *
     * @return true if analysis was successful, false otherwise
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * Sets the success status of the analysis.
     *
     * @param success true if successful, false otherwise
     */
    public void setSuccess(boolean success) {
        this.success = success;
    }

    /**
     * Gets the result message.
     *
     * @return The message describing the result
     */
    public String getMessage() {
        return message;
    }

    /**
     * Sets the result message.
     *
     * @param message The message to set
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * Gets the analysis timestamp.
     *
     * @return The timestamp when analysis was performed
     */
    public String getTimestamp() {
        return timestamp;
    }

    /**
     * Sets the analysis timestamp.
     *
     * @param timestamp The timestamp to set
     */
    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * Gets the restaurant information.
     *
     * @return The place details of the restaurant
     */
    public PlaceDetails getRestaurantInfo() {
        return restaurantInfo;
    }

    /**
     * Sets the restaurant information.
     *
     * @param restaurantInfo The place details to set
     */
    public void setRestaurantInfo(PlaceDetails restaurantInfo) {
        this.restaurantInfo = restaurantInfo;
    }

    /**
     * Gets the halal analysis results.
     *
     * @return The halal cuisine information
     */
    public HalalCuisineInfo getHalalAnalysis() {
        return halalAnalysis;
    }

    /**
     * Sets the halal analysis results.
     *
     * @param halalAnalysis The halal cuisine information to set
     */
    public void setHalalAnalysis(HalalCuisineInfo halalAnalysis) {
        this.halalAnalysis = halalAnalysis;
    }

    /**
     * Gets the path to the generated report.
     *
     * @return The file path of the generated report
     */
    public String getGeneratedReportPath() {
        return generatedReportPath;
    }

    /**
     * Sets the path to the generated report.
     *
     * @param generatedReportPath The report file path to set
     */
    public void setGeneratedReportPath(String generatedReportPath) {
        this.generatedReportPath = generatedReportPath;
    }

    /**
     * Returns a string representation of the analysis result.
     *
     * @return String representation containing key information
     */
    @Override
    public String toString() {
        return "RestaurantAnalysisResult{" +
                "success=" + success +
                ", message='" + message + '\'' +
                ", timestamp='" + timestamp + '\'' +
                ", restaurantInfo=" + (restaurantInfo != null ? restaurantInfo.getName() : "null") +
                ", halalAnalysis=" + (halalAnalysis != null ? halalAnalysis.getCuisine() : "null") +
                ", generatedReportPath='" + generatedReportPath + '\'' +
                ", chefEvaluation=" + (chefEvaluation != null ? chefEvaluation.getOverallComplexity() : "null") +
                '}';
    }
}