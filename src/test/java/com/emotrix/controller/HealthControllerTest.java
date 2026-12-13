package com.emotrix.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HealthControllerTest {
    @Test
    void reportsUp() {
        var body = new HealthController().health();
        assertEquals("UP", body.get("status"));
        assertEquals("EMOTRIX", body.get("application"));
    }
}
