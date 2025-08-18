package net.lab;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.ServletComponentScan;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication(scanBasePackages = {
        "net.lab",
        "net.lab.config",  // Add this to scan your config classes
        "costpermeal",
        "geminianalysis",
        "ingredientspermeal",
        "ingredienttojson",
        "locationanalyzer",
        "ocr",
        "restaurantanalyzer",
        "tokopedia",
})
@ServletComponentScan
@ComponentScan(basePackages = {
        "net.lab",
        "net.lab.config"
})
public class WebApplication extends SpringBootServletInitializer {

    public static void main(String[] args) {
        SpringApplication.run(WebApplication.class, args);
    }

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(WebApplication.class);
    }
}