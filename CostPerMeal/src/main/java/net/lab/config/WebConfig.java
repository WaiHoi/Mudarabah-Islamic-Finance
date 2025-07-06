package net.lab.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.servlet.config.annotation.AsyncSupportConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import java.time.Duration;

/**
 * FIXED WebConfig - Enhanced timeout settings and connection pooling
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /**
     * FIXED: Configure async request timeout - INCREASED to 5 minutes
     */
    @Override
    public void configureAsyncSupport(AsyncSupportConfigurer configurer) {
        // INCREASED: Set timeout to 300 seconds (5 minutes) for complex ingredient processing
        configurer.setDefaultTimeout(300000); // 5 minutes in milliseconds

        System.out.println("✅ CONFIGURED: Async timeout set to 300 seconds (5 minutes)");
    }

    /**
     * ENHANCED: WebClient configuration with optimized settings
     */
    @Bean
    public WebClient.Builder webClientBuilder() {
        // OPTIMIZED: Enhanced connection pool configuration
        ConnectionProvider connectionProvider = ConnectionProvider.builder("cost-per-meal-pool")
                .maxConnections(20) // INCREASED: from 10 to 20
                .maxIdleTime(Duration.ofSeconds(60)) // INCREASED: from 30 to 60 seconds
                .maxLifeTime(Duration.ofMinutes(5)) // INCREASED: from 2 to 5 minutes
                .pendingAcquireMaxCount(50) // INCREASED: from 20 to 50
                .pendingAcquireTimeout(Duration.ofSeconds(15)) // INCREASED: from 5 to 15 seconds
                .evictInBackground(Duration.ofSeconds(30)) // NEW: Background cleanup
                .build();

        // ENHANCED: HTTP client with better timeout configuration
        HttpClient httpClient = HttpClient.create(connectionProvider)
                .responseTimeout(Duration.ofSeconds(60)) // INCREASED: 60 second response timeout
                .option(io.netty.channel.ChannelOption.CONNECT_TIMEOUT_MILLIS, 20000) // INCREASED: 20 second connect
                .option(io.netty.channel.ChannelOption.SO_KEEPALIVE, true) // NEW: Keep connections alive
                .option(io.netty.channel.ChannelOption.TCP_NODELAY, true); // NEW: Reduce latency

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(2 * 1024 * 1024)) // INCREASED: 2MB buffer (from 1MB)
                .defaultHeader("User-Agent", "CostPerMeal-API/1.0")
                .defaultHeader("Accept", "application/json")
                .defaultHeader("Content-Type", "application/json");
    }

    /**
     * NEW: Fast WebClient for quick operations (health checks, etc.)
     */
    @Bean("fastWebClient")
    public WebClient fastWebClient() {
        // Lightweight connection pool for fast operations
        ConnectionProvider fastProvider = ConnectionProvider.builder("fast-pool")
                .maxConnections(10)
                .maxIdleTime(Duration.ofSeconds(30))
                .maxLifeTime(Duration.ofMinutes(2))
                .pendingAcquireMaxCount(20)
                .pendingAcquireTimeout(Duration.ofSeconds(5))
                .build();

        HttpClient fastHttpClient = HttpClient.create(fastProvider)
                .responseTimeout(Duration.ofSeconds(10)) // Quick 10 second timeout
                .option(io.netty.channel.ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000); // 5 second connect

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(fastHttpClient))
                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(512 * 1024)) // 512KB buffer for fast operations
                .build();
    }
}