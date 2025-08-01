package restaurantanalyzer.model;

public class HalalCuisineInfo {
    private final boolean isHalal;
    private final boolean servesPork;
    private final String cuisine;
    private final String explanation;
    private final String confidence;

    public HalalCuisineInfo(boolean isHalal, boolean servesPork, String cuisine, String explanation) {
        this.isHalal = isHalal;
        this.servesPork = servesPork;
        this.cuisine = cuisine;
        this.explanation = explanation;
        this.confidence = "MEDIUM";
    }

    public HalalCuisineInfo(boolean isHalal, boolean servesPork, String cuisine, String explanation, String confidence) {
        this.isHalal = isHalal;
        this.servesPork = servesPork;
        this.cuisine = cuisine;
        this.explanation = explanation;
        this.confidence = confidence;
    }

    public boolean isHalal() { return isHalal; }
    public boolean servesPork() { return servesPork; }
    public String getCuisine() { return cuisine; }
    public String getExplanation() { return explanation; }
    public String getConfidence() { return confidence; }
}