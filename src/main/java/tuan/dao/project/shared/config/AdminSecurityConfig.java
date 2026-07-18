package tuan.dao.project.shared.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Configuration
public class AdminSecurityConfig {

    @Value("${app.admin.api-key}")
    private String adminApiKey;

    @Bean
    public OncePerRequestFilter adminApiKeyFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request,
                                            HttpServletResponse response,
                                            FilterChain chain) throws ServletException, IOException {
                if (request.getRequestURI().startsWith("/api/v1/admin/")) {
                    String key = request.getHeader("X-Admin-Key");
                    if (!adminApiKey.equals(key)) {
                        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        response.getWriter().write("{\"error\":\"Unauthorized\"}");
                        return;
                    }
                }
                chain.doFilter(request, response);
            }
        };
    }
}
