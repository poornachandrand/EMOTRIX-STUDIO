package com.emotrix;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point for the EMOTRIX backend (Spring Boot). The JavaFX client is added in Phase 3. */
@SpringBootApplication
public class EmotrixApplication {
    public static void main(String[] args) {
        SpringApplication.run(EmotrixApplication.class, args);
    }
}
