////package net.lab;
////
////import org.springframework.boot.SpringApplication;
////import org.springframework.boot.autoconfigure.SpringBootApplication;
////import org.springframework.boot.builder.SpringApplicationBuilder;
////import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
////import org.springframework.context.annotation.ComponentScan;
////import org.springframework.scheduling.annotation.EnableAsync;
////
////@SpringBootApplication
////@EnableAsync  // Enable async processing for OCR
////@ComponentScan(basePackages = {
////		"net.lab.controller",    // Scan for controllers (including OCR controller)
////		"net.lab.service",       // Scan for services (including OCR services)
////		"net.lab.config",        // Scan for configurations (including OCR configs)
////		"net.lab.util"           // Scan for utilities
////})
////public class HelloApplication extends SpringBootServletInitializer {
////
////	public static void main(String[] args) {
////		SpringApplication.run(HelloApplication.class, args);
////	}
////
////	@Override
////	protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
////		return application.sources(HelloApplication.class);
////	}
////}
//
//package net.lab;
//
//import org.springframework.boot.SpringApplication;
//import org.springframework.boot.autoconfigure.SpringBootApplication;
//import org.springframework.boot.builder.SpringApplicationBuilder;
//import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
//
//@SpringBootApplication
//public class HelloApplication extends SpringBootServletInitializer {
//
//	public static void main(String[] args) {
//		SpringApplication.run(HelloApplication.class, args);
//	}
//
//	@Override
//	protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
//		return application.sources(HelloApplication.class);
//	}
//}