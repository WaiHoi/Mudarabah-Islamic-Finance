//package com.example.costpermeal;
//
//import io.netty.channel.ChannelOption;
//import io.netty.handler.timeout.ReadTimeoutHandler;
//import io.netty.handler.timeout.WriteTimeoutHandler;
//import org.springframework.boot.SpringApplication;
//import org.springframework.boot.autoconfigure.SpringBootApplication;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.ComponentScan;
//import org.springframework.http.client.reactive.ReactorClientHttpConnector;
//import org.springframework.web.reactive.function.client.WebClient;
//import reactor.netty.http.client.HttpClient;
//
//import java.time.Duration;
//import java.util.concurrent.TimeUnit;
//
//@SpringBootApplication
//@ComponentScan(basePackages = "com.example.costpermeal")
//public class CostPerMealApplication {
//
//    public static void main(String[] args) {
//        System.out.println("=== Starting CostPerMeal Application ===");
//        SpringApplication.run(CostPerMealApplication.class, args);
//        System.out.println("=== Application started successfully ===");
//    }
//
//    @Bean
//    public WebClient.Builder webClientBuilder() {
//        return WebClient.builder();
//    }
//
//    @Bean
//    public WebClient webClient(WebClient.Builder webClientBuilder) {
//        // MUCH more aggressive timeout settings
//        HttpClient httpClient = HttpClient.create()
//                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 90000) // 90 seconds
//                .responseTimeout(Duration.ofSeconds(120)) // 2 minutes
//                .doOnConnected(conn ->
//                        conn.addHandlerLast(new ReadTimeoutHandler(120, TimeUnit.SECONDS)) // 2 minutes
//                                .addHandlerLast(new WriteTimeoutHandler(90, TimeUnit.SECONDS))); // 90 seconds
//
//        return webClientBuilder
//                .clientConnector(new ReactorClientHttpConnector(httpClient))
//                .build();
//    }
//}
