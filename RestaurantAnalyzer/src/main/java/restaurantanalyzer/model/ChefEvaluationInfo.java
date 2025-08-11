package restaurantanalyzer.model;

import java.util.List;

/**
 * Contains information about the complexity evaluation of a chef's work environment.
 * This class analyzes the culinary skills, techniques, and experience level
 * required for a chef working at a particular restaurant.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
public class ChefEvaluationInfo {

    /**
     * Overall complexity level (Low, Medium, High, Very High).
     */
    private String overallComplexity;

    /**
     * Numeric complexity score on a 1-10 scale.
     */
    private double complexityScore;

    /**
     * List of culinary skills required for this establishment.
     */
    private List<String> skillsRequired;

    /**
     * List of complex dishes identified at this restaurant.
     */
    private List<String> complexDishes;

    /**
     * List of cooking techniques used at this establishment.
     */
    private List<String> cookingTechniques;

    /**
     * Description of kitchen equipment and setup requirements.
     */
    private String kitchenDemands;

    /**
     * Required chef experience level (Entry Level, Junior, Sous Chef, etc.).
     */
    private String chefLevelRequired;

    /**
     * Summary of the evaluation analysis.
     */
    private String evaluationSummary;

    /**
     * Confidence level of the evaluation (High, Medium, Low).
     */
    private String confidence;

    /**
     * Default constructor for ChefEvaluationInfo.
     */
    public ChefEvaluationInfo() {}

    /**
     * Constructor with basic evaluation information.
     *
     * @param overallComplexity The overall complexity level
     * @param complexityScore Numeric score (1-10)
     * @param chefLevelRequired Required chef experience level
     * @param evaluationSummary Summary of the evaluation
     */
    public ChefEvaluationInfo(String overallComplexity, double complexityScore, String chefLevelRequired, String evaluationSummary) {
        this.overallComplexity = overallComplexity;
        this.complexityScore = complexityScore;
        this.chefLevelRequired = chefLevelRequired;
        this.evaluationSummary = evaluationSummary;
    }

    /**
     * Gets the overall complexity level.
     *
     * @return The complexity level description
     */
    public String getOverallComplexity() { return overallComplexity; }

    /**
     * Sets the overall complexity level.
     *
     * @param overallComplexity The complexity level to set
     */
    public void setOverallComplexity(String overallComplexity) { this.overallComplexity = overallComplexity; }

    /**
     * Gets the numeric complexity score.
     *
     * @return The complexity score (1-10)
     */
    public double getComplexityScore() { return complexityScore; }

    /**
     * Sets the numeric complexity score.
     *
     * @param complexityScore The score to set (1-10)
     */
    public void setComplexityScore(double complexityScore) { this.complexityScore = complexityScore; }

    /**
     * Gets the list of required skills.
     *
     * @return List of culinary skills required
     */
    public List<String> getSkillsRequired() { return skillsRequired; }

    /**
     * Sets the list of required skills.
     *
     * @param skillsRequired List of skills to set
     */
    public void setSkillsRequired(List<String> skillsRequired) { this.skillsRequired = skillsRequired; }

    /**
     * Gets the list of complex dishes.
     *
     * @return List of complex dishes identified
     */
    public List<String> getComplexDishes() { return complexDishes; }

    /**
     * Sets the list of complex dishes.
     *
     * @param complexDishes List of dishes to set
     */
    public void setComplexDishes(List<String> complexDishes) { this.complexDishes = complexDishes; }

    /**
     * Gets the list of cooking techniques.
     *
     * @return List of cooking techniques used
     */
    public List<String> getCookingTechniques() { return cookingTechniques; }

    /**
     * Sets the list of cooking techniques.
     *
     * @param cookingTechniques List of techniques to set
     */
    public void setCookingTechniques(List<String> cookingTechniques) { this.cookingTechniques = cookingTechniques; }

    /**
     * Gets the kitchen demands description.
     *
     * @return Description of kitchen requirements
     */
    public String getKitchenDemands() { return kitchenDemands; }

    /**
     * Sets the kitchen demands description.
     *
     * @param kitchenDemands Kitchen requirements to set
     */
    public void setKitchenDemands(String kitchenDemands) { this.kitchenDemands = kitchenDemands; }

    /**
     * Gets the required chef level.
     *
     * @return The chef experience level required
     */
    public String getChefLevelRequired() { return chefLevelRequired; }

    /**
     * Sets the required chef level.
     *
     * @param chefLevelRequired The chef level to set
     */
    public void setChefLevelRequired(String chefLevelRequired) { this.chefLevelRequired = chefLevelRequired; }

    /**
     * Gets the evaluation summary.
     *
     * @return Summary of the evaluation
     */
    public String getEvaluationSummary() { return evaluationSummary; }

    /**
     * Sets the evaluation summary.
     *
     * @param evaluationSummary The summary to set
     */
    public void setEvaluationSummary(String evaluationSummary) { this.evaluationSummary = evaluationSummary; }

    /**
     * Gets the confidence level.
     *
     * @return The confidence level of the evaluation
     */
    public String getConfidence() { return confidence; }

    /**
     * Sets the confidence level.
     *
     * @param confidence The confidence level to set
     */
    public void setConfidence(String confidence) { this.confidence = confidence; }

    /**
     * Returns a string representation of the chef evaluation.
     *
     * @return String containing key evaluation details
     */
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