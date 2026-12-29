package com.vita.agent.context;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vita.agent.common.Result;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
public class UserContextFilter extends OncePerRequestFilter {
    private final ObjectMapper json;

    public UserContextFilter(ObjectMapper json) {
        this.json = json;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        try {
            long userId;
            try {
                userId = Long.parseLong(Optional.ofNullable(request.getHeader("X-User-Id")).orElse("1001"));
                if (userId <= 0) throw new NumberFormatException();
            } catch (NumberFormatException invalidId) {
                response.setStatus(400);
                response.setContentType("application/json;charset=UTF-8");
                json.writeValue(response.getOutputStream(), Result.error(400, "无效的用户 ID"));
                return;
            }
            String role = Optional.ofNullable(request.getHeader("X-User-Role")).orElse("USER");
            UserContext.bind(new UserContext.Identity(userId, role));
            chain.doFilter(request, response);
        } finally {
            UserContext.clear();
        }
    }
}
