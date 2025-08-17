package restaurantanalyzer.model;

import java.time.LocalDateTime;

// Represents the complete result of a restaurant analysis operation
public class RestaurantAnalysisResult {

    // Indicates whether the analysis was successful
    private boolean success;

    // Message describing the result or any errors encountered
    private String message;

    // Timestamp when the analysis was performed
    private String timestamp;

    // Detailed information about the restaurant
    private PlaceDetails restaurantInfo;

    // Results of the halal cuisine analysis
    private HalalCuisineInfo halalAnalysis;

    // Path to any generated report file
    private String generatedReportPath;

    // Results of the chef complexity evaluation
    private ChefEvaluationInfo chefEvaluation;

    // Default constructor that initializes the timestamp to current time
    public RestaurantAnalysisResult() {
        this.timestamp = LocalDateTime.now().toString();
    }

    // Gets the chef evaluation results
    public ChefEvaluationInfo getChefEvaluation() {
        return chefEvaluation;
    }

    // Sets the chef evaluation results
    public void setChefEvaluation(ChefEvaluationInfo chefEvaluation) {
        this.chefEvaluation = chefEvaluation;
    }

    // Checks if the analysis was successful
    public boolean isSuccess() {
        return success;
    }

    // Sets the success status of the analysis
    public void setSuccess(boolean success) {
        this.success = success;
    }

    // Gets the result message
    public String getMessage() {
        return message;
    }

    // Sets the result message
    public void setMessage(String message) {
        this.message = message;
    }

    // Gets the analysis timestamp
    public String getTimestamp() {
        return timestamp;
    }

    // Sets the analysis timestamp
    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    // Gets the restaurant information
    public PlaceDetails getRestaurantInfo() {
        return restaurantInfo;
    }

    // Sets the restaurant information
    public void setRestaurantInfo(PlaceDetails restaurantInfo) {
        this.restaurantInfo = restaurantInfo;
    }

    // Gets the halal analysis results
    public HalalCuisineInfo getHalalAnalysis() {
        return halalAnalysis;
    }

    // Sets the halal analysis results
    public void setHalalAnalysis(HalalCuisineInfo halalAnalysis) {
        this.halalAnalysis = halalAnalysis;
    }

    // Gets the path to the generated report
    public String getGeneratedReportPath() {
        return generatedReportPath;
    }

    // Sets the path to the generated report
    public void setGeneratedReportPath(String generatedReportPath) {
        this.generatedReportPath = generatedReportPath;
    }

    // Returns a string representation of the analysis result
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