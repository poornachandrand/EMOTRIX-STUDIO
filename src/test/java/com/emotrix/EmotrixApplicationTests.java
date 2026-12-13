package com.emotrix;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Smoke test: the Spring context, JPA mappings and security configuration all start on in-memory H2. */
@SpringBootTest
@ActiveProfiles("test")
class EmotrixApplicationTests {
    @Test void contextLoads() { }
}
