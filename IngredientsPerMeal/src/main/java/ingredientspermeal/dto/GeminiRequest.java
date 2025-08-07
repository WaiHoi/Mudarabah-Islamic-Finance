/**
 * GeminiRequest.java
 */
package ingredientspermeal.dto;

import java.util.List;

/**
 * Data Transfer Object for Google Gemini AI API requests.
 *
 * <p>This class represents the request structure expected by the Gemini AI API.
 * It contains a list of content objects that hold the actual text prompts
 * to be processed by the AI model.</p>
 *
 * <p>The structure follows the Gemini API specification:
 * - contents: array of content objects
 * - content.parts: array of part objects containing text</p>
 *
 * @author Generated
 * @version 1.0
 * @since 1.0
 */
public class GeminiRequest {

    /**
     * List of content objects containing the prompts to send to the AI.
     */
    private List<Content> contents;

    /**
     * Default constructor for JSON deserialization.
     */
    public GeminiRequest() {}

    /**
     * Constructs a GeminiRequest with the specified content list.
     *
     * @param contents the list of content objects to include in the request
     */
    public GeminiRequest(List<Content> contents) {
        this.contents = contents;
    }

    /**
     * Gets the list of content objects.
     *
     * @return the content list
     */
    public List<Content> getContents() {
        return contents;
    }

    /**
     * Sets the list of content objects.
     *
     * @param contents the content list to set
     */
    public void setContents(List<Content> contents) {
        this.contents = contents;
    }

    /**
     * Represents a content object within a Gemini request.
     *
     * <p>Each content object contains a list of parts, where each part
     * can contain different types of data (text, images, etc.). For this
     * application, only text parts are used.</p>
     */
    public static class Content {

        /**
         * List of parts that make up this content.
         */
        private List<Part> parts;

        /**
         * Default constructor for JSON deserialization.
         */
        public Content() {}

        /**
         * Constructs a Content with the specified parts list.
         *
         * @param parts the list of parts to include in this content
         */
        public Content(List<Part> parts) {
            this.parts = parts;
        }

        /**
         * Gets the list of parts.
         *
         * @return the parts list
         */
        public List<Part> getParts() {
            return parts;
        }

        /**
         * Sets the list of parts.
         *
         * @param parts the parts list to set
         */
        public void setParts(List<Part> parts) {
            this.parts = parts;
        }
    }

    /**
     * Represents a part within a content object.
     *
     * <p>A part contains the actual data to be processed by the AI.
     * This implementation only supports text parts, but the Gemini API
     * can also handle images and other media types.</p>
     */
    public static class Part {

        /**
         * The text content of this part.
         */
        private String text;

        /**
         * Default constructor for JSON deserialization.
         */
        public Part() {}

        /**
         * Constructs a Part with the specified text content.
         *
         * @param text the text content for this part
         */
        public Part(String text) {
            this.text = text;
        }

        /**
         * Gets the text content.
         *
         * @return the text content
         */
        public String getText() {
            return text;
        }

        /**
         * Sets the text content.
         *
         * @param text the text content to set
         */
        public void setText(String text) {
            this.text = text;
        }
    }
}