package tokopedia;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for Tokopedia API integration.
 *
 * <p>This class holds configuration values for connecting to the Tokopedia API,
 * including base URL and GraphQL-specific properties. Properties are loaded
 * from application configuration files with the prefix "tokopedia.api".</p>
 *
 * <p>Example configuration:</p>
 * <pre>
 * tokopedia.api.base-url=https://gql.tokopedia.com
 * tokopedia.api.graphql.operation-name=SearchProductV5Query
 * tokopedia.api.graphql.params-template=...
 * tokopedia.api.graphql.query=...
 * </pre>
 *
 * @author Generated
 * @version 1.0
 * @since 1.0
 */
@ConfigurationProperties(prefix = "tokopedia.api")
public class TokopediaApiProperties {

    /** The base URL for Tokopedia API endpoints */
    private String baseUrl;

    /** GraphQL-specific configuration properties */
    private GraphqlProperties graphql = new GraphqlProperties();

    /**
     * Gets the base URL for Tokopedia API.
     *
     * @return the base URL string
     */
    public String getBaseUrl() {
        return baseUrl;
    }

    /**
     * Sets the base URL for Tokopedia API.
     *
     * @param baseUrl the base URL to set
     */
    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /**
     * Gets the GraphQL configuration properties.
     *
     * @return the GraphQL properties object
     */
    public GraphqlProperties getGraphql() {
        return graphql;
    }

    /**
     * Sets the GraphQL configuration properties.
     *
     * @param graphql the GraphQL properties to set
     */
    public void setGraphql(GraphqlProperties graphql) {
        this.graphql = graphql;
    }

    /**
     * Nested configuration class for GraphQL-specific properties.
     *
     * <p>Contains configuration for GraphQL operations including operation names,
     * parameter templates, and query definitions used when communicating with
     * Tokopedia's GraphQL API.</p>
     */
    public static class GraphqlProperties {

        /** The GraphQL operation name for queries */
        private String operationName;

        /** Template for GraphQL query parameters */
        private String paramsTemplate;

        /** The GraphQL query definition */
        private String query;

        /**
         * Gets the GraphQL operation name.
         *
         * @return the operation name
         */
        public String getOperationName() {
            return operationName;
        }

        /**
         * Sets the GraphQL operation name.
         *
         * @param operationName the operation name to set
         */
        public void setOperationName(String operationName) {
            this.operationName = operationName;
        }

        /**
         * Gets the GraphQL parameters template.
         *
         * @return the parameters template string
         */
        public String getParamsTemplate() {
            return paramsTemplate;
        }

        /**
         * Sets the GraphQL parameters template.
         *
         * @param paramsTemplate the parameters template to set
         */
        public void setParamsTemplate(String paramsTemplate) {
            this.paramsTemplate = paramsTemplate;
        }

        /**
         * Gets the GraphQL query definition.
         *
         * @return the query string
         */
        public String getQuery() {
            return query;
        }

        /**
         * Sets the GraphQL query definition.
         *
         * @param query the query string to set
         */
        public void setQuery(String query) {
            this.query = query;
        }
    }
}