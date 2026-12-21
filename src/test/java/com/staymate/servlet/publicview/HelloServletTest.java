package com.staymate.servlet.publicview;

import static org.junit.jupiter.api.Assertions.*;
import jakarta.servlet.annotation.WebServlet;
import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;

class HelloServletTest {
    @Test void mapsHello() {
        WebServlet mapping = HelloServlet.class.getAnnotation(WebServlet.class);
        assertArrayEquals(new String[]{"/hello"}, mapping.urlPatterns());
    }

    @Test void viewExistsInsideProtectedDirectory() {
        assertTrue(HelloServlet.VIEW.startsWith("/WEB-INF/"));
        assertTrue(Files.isRegularFile(Path.of("src/main/webapp" + HelloServlet.VIEW)));
    }
}
