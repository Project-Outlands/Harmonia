package top.outlands.harmonia.integration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProjectSmokeTest {
    @Test
    void runsOnJava25() {
        assertEquals(25, Runtime.version().feature());
    }
}
