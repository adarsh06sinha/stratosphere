package com.stratosphere.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stratosphere.api.wrapper.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class SecurityErrorHandlers {

    private final ObjectMapper mapper;

    public SecurityErrorHandlers(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public AuthenticationEntryPoint unauthorizedEntryPoint() {
        return (HttpServletRequest req, HttpServletResponse res, AuthenticationException ex) ->
                write(res, HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED",
                      ex.getMessage() == null ? "Authentication required" : ex.getMessage());
    }

    public AccessDeniedHandler forbiddenHandler() {
        return (HttpServletRequest req, HttpServletResponse res, AccessDeniedException ex) ->
                write(res, HttpStatus.FORBIDDEN, "FORBIDDEN",
                      "You do not have permission to access this resource");
    }

    private void write(HttpServletResponse res, HttpStatus status, String code, String message) throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        var body = ApiResponse.<Void>error(code, message);
        mapper.writeValue(res.getOutputStream(), body);
    }
}
