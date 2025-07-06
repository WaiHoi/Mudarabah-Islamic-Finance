package net.lab.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class OcrRequest {

    // URL parameters for each document type
    @JsonProperty("ektpUrl")
    private String ektpUrl;

    @JsonProperty("menuUrl")
    private String menuUrl;

    @JsonProperty("planUrl")
    private String planUrl;

    @JsonProperty("bankstatementUrl")
    private String bankstatementUrl;

    @JsonProperty("generalUrl")
    private String generalUrl;

    // Default constructor
    public OcrRequest() {}

    // Constructor with all fields
    public OcrRequest(String ektpUrl, String menuUrl, String planUrl, String bankstatementUrl, String generalUrl) {
        this.ektpUrl = ektpUrl;
        this.menuUrl = menuUrl;
        this.planUrl = planUrl;
        this.bankstatementUrl = bankstatementUrl;
        this.generalUrl = generalUrl;
    }

    // Getters and setters
    public String getEktpUrl() {
        return ektpUrl;
    }

    public void setEktpUrl(String ektpUrl) {
        this.ektpUrl = ektpUrl;
    }

    public String getMenuUrl() {
        return menuUrl;
    }

    public void setMenuUrl(String menuUrl) {
        this.menuUrl = menuUrl;
    }

    public String getPlanUrl() {
        return planUrl;
    }

    public void setPlanUrl(String planUrl) {
        this.planUrl = planUrl;
    }

    public String getBankstatementUrl() {
        return bankstatementUrl;
    }

    public void setBankstatementUrl(String bankstatementUrl) {
        this.bankstatementUrl = bankstatementUrl;
    }

    public String getGeneralUrl() {
        return generalUrl;
    }

    public void setGeneralUrl(String generalUrl) {
        this.generalUrl = generalUrl;
    }

    @Override
    public String toString() {
        return "OcrRequest{" +
                "ektpUrl='" + ektpUrl + '\'' +
                ", menuUrl='" + menuUrl + '\'' +
                ", planUrl='" + planUrl + '\'' +
                ", bankstatementUrl='" + bankstatementUrl + '\'' +
                ", generalUrl='" + generalUrl + '\'' +
                '}';
    }
}