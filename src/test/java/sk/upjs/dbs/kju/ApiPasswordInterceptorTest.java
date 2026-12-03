package sk.upjs.dbs.kju;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiPasswordInterceptorTest {

    private static final String API_PASSWORD = "test-password";

    private final ApiPasswordInterceptor interceptor = new ApiPasswordInterceptor(API_PASSWORD);

    @Test
    void rejectsMissingPasswordWithUnauthorizedApiError() throws Exception {
        var request = new MockHttpServletRequest("GET", "/branches");
        var response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));

        assertEquals(401, response.getStatus());
        assertEquals("application/json;charset=UTF-8", response.getContentType());
        assertEquals("{\"status\":401,\"message\":\"Missing or invalid API password\"}",
                response.getContentAsString());
    }

    @Test
    void rejectsIncorrectPassword() throws Exception {
        var request = new MockHttpServletRequest("GET", "/branches");
        request.addHeader("X-API-Password", "wrong-password");
        var response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));

        assertEquals(401, response.getStatus());
    }

    @Test
    void acceptsCorrectPassword() throws Exception {
        var request = new MockHttpServletRequest("GET", "/branches");
        request.addHeader("X-API-Password", API_PASSWORD);
        var response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
    }
}