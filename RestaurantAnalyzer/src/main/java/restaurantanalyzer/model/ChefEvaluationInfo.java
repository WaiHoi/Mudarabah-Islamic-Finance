package restaurantanalyzer.model;

import java.util.List;

// Contains information about the complexity evaluation of a chef's work environment
public class ChefEvaluationInfo {

    // Overall complexity level (Low, Medium, High, Very High)
    private String overallComplexity;

    // Numeric complexity score on a 1-10 scale
    private double complexityScore;

    // List of culinary skills required for this establishment
    private List<String> skillsRequired;

    // List of complex dishes identified at this restaurant
    private List<String> complexDishes;

    // List of cooking techniques used at this establishment
    private List<String> cookingTechniques;

    // Description of kitchen equipment and setup requirements
    private String kitchenDemands;

    // Required chef experience level (Entry Level, Junior, Sous Chef, etc.)
    private String chefLevelRequired;

    // Summary of the evaluation analysis
    private String evaluationSummary;

    // Confidence level of the evaluation (High, Medium, Low)
    private String confidence;

    // Default constructor
    public ChefEvaluationInfo() {}

    // Constructor with basic evaluation information
    public ChefEvaluationInfo(String overallComplexity, double complexityScore, String chefLevelRequired, String evaluationSummary) {
        this.overallComplexity = overallComplexity;
        this.complexityScore = complexityScore;
        this.chefLevelRequired = chefLevelRequired;
        this.evaluationSummary = evaluationSummary;
    }

    // Gets the overall complexity level
    public String getOverallComplexity() { return overallComplexity; }

    // Sets the overall complexity level
    public void setOverallComplexity(String overallComplexity) { this.overallComplexity = overallComplexity; }

    // Gets the numeric complexity score
    public double getComplexityScore() { return complexityScore; }

    // Sets the numeric complexity score
    public void setComplexityScore(double complexityScore) { this.complexityScore = complexityScore; }

    // Gets the list of required skills
    public List<String> getSkillsRequired() { return skillsRequired; }

    // Sets the list of required skills
    public void setSkillsRequired(List<String> skillsRequired) { this.skillsRequired = skillsRequired; }

    // Gets the list of complex dishes
    public List<String> getComplexDishes() { return complexDishes; }

    // Sets the list of complex dishes
    public void setComplexDishes(List<String> complexDishes) { this.complexDishes = complexDishes; }

    // Gets the list of cooking techniques
    public List<String> getCookingTechniques() { return cookingTechniques; }

    // Sets the list of cooking techniques
    public void setCookingTechniques(List<String> cookingTechniques) { this.cookingTechniques = cookingTechniques; }

    // Gets the kitchen demands description
    public String getKitchenDemands() { return kitchenDemands; }

    // Sets the kitchen demands description
    public void setKitchenDemands(String kitchenDemands) { this.kitchenDemands = kitchenDemands; }

    // Gets the required chef level
    public String getChefLevelRequired() { return chefLevelRequired; }

    // Sets the required chef level
    public void setChefLevelRequired(String chefLevelRequired) { this.chefLevelRequired = chefLevelRequired; }

    // Gets the evaluation summary
    public String getEvaluationSummary() { return evaluationSummary; }

    // Sets the evaluation summary
    public void setEvaluationSummary(String evaluationSummary) { this.evaluationSummary = evaluationSummary; }

    // Gets the confidence level
    public String getConfidence() { return confidence; }

    // Sets the confidence level
    public void setConfidence(String confidence) { this.confidence = confidence; }

    // Returns a string representation of the chef evaluation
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