package ingredientspermeal.dto;

import java.util.List;

/**
 * DTO for Google Gemini AI API responses
 */
public class GeminiResponse {

    private List<Candidate> candidates;

    public GeminiResponse() {}

    public GeminiResponse(List<Candidate> candidates) {
        this.candidates = candidates;
    }

    public List<Candidate> getCandidates() {
        return candidates;
    }

    public void setCandidates(List<Candidate> candidates) {
        this.candidates = candidates;
    }

    /**
     * Candidate response from the AI model
     */
    public static class Candidate {
        private Content content;
        private String finishReason;
        private int index;

        public Candidate() {}

        public Candidate(Content content, String finishReason, int index) {
            this.content = content;
            this.finishReason = finishReason;
            this.index = index;
        }

        public Content getContent() {
            return content;
        }

        public void setContent(Content content) {
            this.content = content;
        }

        public String getFinishReason() {
            return finishReason;
        }

        public void setFinishReason(String finishReason) {
            this.finishReason = finishReason;
        }

        public int getIndex() {
            return index;
        }

        public void setIndex(int index) {
            this.index = index;
        }
    }

    /**
     * Content within a candidate response
     */
    public static class Content {
        private List<Part> parts;
        private String role;

        public Content() {}

        public Content(List<Part> parts, String role) {
            this.parts = parts;
            this.role = role;
        }

        public List<Part> getParts() {
            return parts;
        }

        public void setParts(List<Part> parts) {
            this.parts = parts;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }
    }

    /**
     * Part of the generated content
     */
    public static class Part {
        private String text;

        public Part() {}

        public Part(String text) {
            this.text = text;
        }

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = text;
        }
    }
}