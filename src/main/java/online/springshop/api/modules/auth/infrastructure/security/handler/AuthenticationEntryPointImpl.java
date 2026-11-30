package online.springshop.api.modules.auth.infrastructure.security.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.auth.infrastructure.security.exception.AccessTokenException;
import online.springshop.api.shared.exception.ExceptionDetails;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;

@Component
@RequiredArgsConstructor
public class AuthenticationEntryPointImpl implements AuthenticationEntryPoint
{
    private final ObjectMapper objectMapper;

    @Override
    public void commence (
        HttpServletRequest request,
        HttpServletResponse response,
        AuthenticationException authException
    ) throws IOException, ServletException
    {
        String message = AccessTokenException.class.isAssignableFrom(authException.getClass()) ?
            authException.getMessage() : "Authentication is required to access this resource";

        ExceptionDetails exceptionDetails = ExceptionDetails.builder()
            .title("Unauthorized access")
            .message(message)
            .status(HttpServletResponse.SC_UNAUTHORIZED)
            .instance(URI.create(request.getRequestURI()))
            .build();

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(exceptionDetails));
    }
}
