package restaurantanalyzer.model;

import java.util.List;

public class ChefEvaluationInfo {
    private String overallComplexity;
    private double complexityScore; // 1-10 scale
    private List<String> skillsRequired;
    private List<String> complexDishes;
    private List<String> cookingTechniques;
    private String kitchenDemands;
    private String chefLevelRequired;
    private String evaluationSummary;
    private String confidence;

    public ChefEvaluationInfo() {}

    public ChefEvaluationInfo(String overallComplexity, double complexityScore, String chefLevelRequired, String evaluationSummary) {
        this.overallComplexity = overallComplexity;
        this.complexityScore = complexityScore;
        this.chefLevelRequired = chefLevelRequired;
        this.evaluationSummary = evaluationSummary;
    }

    // Getters and Setters
    public String getOverallComplexity() { return overallComplexity; }
    public void setOverallComplexity(String overallComplexity) { this.overallComplexity = overallComplexity; }

    public double getComplexityScore() { return complexityScore; }
    public void setComplexityScore(double complexityScore) { this.complexityScore = complexityScore; }

    public List<String> getSkillsRequired() { return skillsRequired; }
    public void setSkillsRequired(List<String> skillsRequired) { this.skillsRequired = skillsRequired; }

    public List<String> getComplexDishes() { return complexDishes; }
    public void setComplexDishes(List<String> complexDishes) { this.complexDishes = complexDishes; }

    public List<String> getCookingTechniques() { return cookingTechniques; }
    public void setCookingTechniques(List<String> cookingTechniques) { this.cookingTechniques = cookingTechniques; }

    public String getKitchenDemands() { return kitchenDemands; }
    public void setKitchenDemands(String kitchenDemands) { this.kitchenDemands = kitchenDemands; }

    public String getChefLevelRequired() { return chefLevelRequired; }
    public void setChefLevelRequired(String chefLevelRequired) { this.chefLevelRequired = chefLevelRequired; }

    public String getEvaluationSummary() { return evaluationSummary; }
    public void setEvaluationSummary(String evaluationSummary) { this.evaluationSummary = evaluationSummary; }

    public String getConfidence() { return confidence; }
    public void setConfidence(String confidence) { this.confidence = confidence; }

    @Override
    public String toString() {
        return "ChefEvaluationInfo{" +
                "overallComplexity='" + overallComplexity + '\'' +
                ", complexityScore=" + complexityScore +
                ", chefLevelRequired='" + chefLevelRequired + '\'' +
                ", evaluationSummary='" + evaluationSummary + '\'' +
                '}';
    }
}