package restaurantanalyzer.model;

import java.time.LocalDateTime;

public class RestaurantAnalysisResult {
    private boolean success;
    private String message;
    private String timestamp;
    private PlaceDetails restaurantInfo;
    private HalalCuisineInfo halalAnalysis;
    private String generatedReportPath;
    private ChefEvaluationInfo chefEvaluation;

    // Add these getter/setter methods:
    public ChefEvaluationInfo getChefEvaluation() {
        return chefEvaluation;
    }

    public void setChefEvaluation(ChefEvaluationInfo chefEvaluation) {
        this.chefEvaluation = chefEvaluation;
    }


    public RestaurantAnalysisResult() {
        this.timestamp = LocalDateTime.now().toString();
    }

    // Getters and setters
    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public PlaceDetails getRestaurantInfo() {
        return restaurantInfo;
    }

    public void setRestaurantInfo(PlaceDetails restaurantInfo) {
        this.restaurantInfo = restaurantInfo;
    }

    public HalalCuisineInfo getHalalAnalysis() {
        return halalAnalysis;
    }

    public void setHalalAnalysis(HalalCuisineInfo halalAnalysis) {
        this.halalAnalysis = halalAnalysis;
    }

    public String getGeneratedReportPath() {
        return generatedReportPath;
    }

    public void setGeneratedReportPath(String generatedReportPath) {
        this.generatedReportPath = generatedReportPath;
    }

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