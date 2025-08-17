package tokopedia;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Configuration properties for Tokopedia API integration
@ConfigurationProperties(prefix = "tokopedia.api")
public class TokopediaApiProperties {

    // The base URL for Tokopedia API endpoints
    private String baseUrl;

    // GraphQL-specific configuration properties
    private GraphqlProperties graphql = new GraphqlProperties();

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public GraphqlProperties getGraphql() {
        return graphql;
    }

    public void setGraphql(GraphqlProperties graphql) {
        this.graphql = graphql;
    }

    // Nested configuration class for GraphQL-specific properties
    public static class GraphqlProperties {

        // The GraphQL operation name for queries
        private String operationName;

        // Template for GraphQL query parameters
        private String paramsTemplate;

        // The GraphQL query definition
        private String query;

        public String getOperationName() {
            return operationName;
        }

        public void setOperationName(String operationName) {
            this.operationName = operationName;
        }

        public String getParamsTemplate() {
            return paramsTemplate;
        }

        public void setParamsTemplate(String paramsTemplate) {
            this.paramsTemplate = paramsTemplate;
        }

        public String getQuery() {
            return query;
        }

        public void setQuery(String query) {
            this.query = query;
        }
    }
}