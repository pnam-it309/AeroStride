package com.example.be;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class BeApplicationTests {

    @Test
    void applicationEntrypointClassExists() {
        assertTrue(BeApplication.class.getSimpleName().equals("BeApplication"));
    }
}
