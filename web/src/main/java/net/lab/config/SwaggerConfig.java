package net.lab.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    @Value("${swagger.server.url:http://localhost:8080}")
    private String serverUrl;

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("SMU AHOI Service API")
                        .version("1.0.0")
                        .description("API documentation for SMU AHOI Service")
                        .contact(new Contact()
                                .name("SMU AHOI Team")
                                .email("support@smu-ahoi.com")))
                .servers(List.of(
                        new Server().url(serverUrl + contextPath).description("Current server"),
                        new Server().url("https://smu-ahoi-service-n-tco.com").description("Production server"),
                        new Server().url("http://localhost:8080").description("Local development server")
                ));
    }

    @Bean
    public GroupedOpenApi publicApi() {
        return GroupedOpenApi.builder()
                .group("smu-ahoi-service")
                .pathsToMatch("/**")
                .build();
    }

    @Bean
    public GroupedOpenApi costPerMealApi() {
        return GroupedOpenApi.builder()
                .group("cost-per-meal")
                .pathsToMatch("/cost/**", "/meal/**")
                .build();
    }

    @Bean
    public GroupedOpenApi restaurantApi() {
        return GroupedOpenApi.builder()
                .group("restaurant-analyzer")
                .pathsToMatch("/restaurant/**", "/analyze/**")
                .build();
    }

    @Bean
    public GroupedOpenApi locationApi() {
        return GroupedOpenApi.builder()
                .group("location-analyzer")
                .pathsToMatch("/location/**")
                .build();
    }
}