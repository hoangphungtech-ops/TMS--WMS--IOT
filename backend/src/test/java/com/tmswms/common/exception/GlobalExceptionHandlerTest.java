package com.tmswms.common.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    @Test
    void missingResourceIsReportedAsNotFound() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/missing");

        ProblemDetail problem = handler.handleNotFound(
                new NoResourceFoundException(HttpMethod.GET, "/missing", "/missing"),
                request
        );

        assertEquals(404, problem.getStatus());
        assertEquals("NOT_FOUND", problem.getTitle());
    }
}
