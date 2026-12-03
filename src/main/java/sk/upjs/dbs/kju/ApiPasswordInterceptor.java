package sk.upjs.dbs.kju;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class ApiPasswordInterceptor implements HandlerInterceptor {

    private static final String PASSWORD_HEADER = "X-API-Password";
    private static final String UNAUTHORIZED_RESPONSE =
            "{\"status\":401,\"message\":\"Missing or invalid API password\"}";

    private final byte[] expectedPassword;

    public ApiPasswordInterceptor(@Value("${api.password}") String expectedPassword) {
        if (expectedPassword == null || expectedPassword.isBlank()) {
            throw new IllegalArgumentException("API password must not be blank");
        }
        this.expectedPassword = expectedPassword.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String providedPassword = request.getHeader(PASSWORD_HEADER);
        if (providedPassword != null && MessageDigest.isEqual(
                expectedPassword, providedPassword.getBytes(StandardCharsets.UTF_8))) {
            return true;
        }

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(UNAUTHORIZED_RESPONSE);
        return false;
    }
}