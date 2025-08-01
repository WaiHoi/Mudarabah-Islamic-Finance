package tokopedia;  // <-- Changed this line

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "tokopedia.api")
public class TokopediaApiProperties {

    private String baseUrl;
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

    public static class GraphqlProperties {
        private String operationName;
        private String paramsTemplate;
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