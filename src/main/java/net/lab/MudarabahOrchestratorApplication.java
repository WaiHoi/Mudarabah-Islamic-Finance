//package net.lab;
//
//import org.springframework.boot.SpringApplication;
//import org.springframework.boot.autoconfigure.SpringBootApplication;
//import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
//import org.springframework.boot.builder.SpringApplicationBuilder;
//import org.springframework.context.annotation.Bean;
//import org.springframework.web.reactive.function.client.WebClient;
//import org.springframework.http.client.reactive.ReactorClientHttpConnector;
//import reactor.netty.http.client.HttpClient;
//import org.springframework.web.cors.CorsConfiguration;
//import org.springframework.web.cors.reactive.CorsWebFilter;
//import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
//
//import java.time.Duration;
//
///**
// * Main Application class for Mudarabah Orchestrator using WebFlux
// * This WAR file will run all 5 JAR APIs when deployed using reactive programming
// */
//@SpringBootApplication
//public class MudarabahOrchestratorApplication extends SpringBootServletInitializer {
//
//    @Override
//    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
//        return application.sources(MudarabahOrchestratorApplication.class);
//    }
//
//    public static void main(String[] args) {
//        SpringApplication.run(MudarabahOrchestratorApplication.class, args);
//    }
//
//    /**
//     * Configure WebClient with custom settings for API communication
//     */
//    @Bean
//    public WebClient webClient() {
//        HttpClient httpClient = HttpClient.create()
//                .responseTimeout(Duration.ofSeconds(30))
//                .followRedirect(true);
//
//        return WebClient.builder()
//                .clientConnector(new ReactorClientHttpConnector(httpClient))
//                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(50 * 1024 * 1024)) // 50MB
//                .build();
//    }
//
//    /**
//     * Configure CORS for cross-origin requests
//     */
//    @Bean
//    public CorsWebFilter corsWebFilter() {
//        CorsConfiguration corsConfig = new CorsConfiguration();
//        corsConfig.setAllowCredentials(false);
//        corsConfig.addAllowedOriginPattern("*");
//        corsConfig.addAllowedMethod("*");
//        corsConfig.addAllowedHeader("*");
//
//        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
//        source.registerCorsConfiguration("/**", corsConfig);
//
//        return new CorsWebFilter(source);
//    }
//}