package com.shortly.urlshortener;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * ==============================================================================
 * 🚀 WHAT IS UrlShortenerApplication?
 * ==============================================================================
 * This class is the MAIN ENTRY POINT of the entire Spring Boot application.
 *
 * Real-Life Analogy:
 * Think of this class as the master ignition switch and electrical panel in a factory.
 * When you press start:
 *  1. It powers up the generator (Spring ApplicationContext / IoC Container).
 *  2. It scans all factory departments (controllers, services, repositories).
 *  3. It connects the power cables and pipes (Dependency Injection / Autowiring).
 *  4. It opens the factory reception doors (Embedded Tomcat Web Server on port 8080).
 *
 * Key Annotations:
 * - {@link SpringBootApplication}: A convenience 3-in-1 annotation combining:
 *    a) {@code @Configuration}: Declares this class as a source of bean definitions.
 *    b) {@code @EnableAutoConfiguration}: Tells Spring Boot to guess and configure beans
 *       based on classpath libraries (e.g. configuring DataSource if postgres is present).
 *    c) {@code @ComponentScan}: Scans all sub-packages under {@code com.shortly.urlshortener}
 *       for Spring-managed components ({@code @RestController}, {@code @Service}, {@code @Repository}).
 * ==============================================================================
 */
@SpringBootApplication
public class UrlShortenerApplication {

    /**
     * Standard Java main method.
     * When you execute `java -jar app.jar` or `mvn spring-boot:run`, JVM starts execution here.
     *
     * @param args command-line arguments passed at startup
     */
    public static void main(String[] args) {
        // SpringApplication.run() starts the embedded web server (Tomcat),
        // boots the ApplicationContext, and initializes all singleton beans.
        SpringApplication.run(UrlShortenerApplication.class, args);
    }
}
