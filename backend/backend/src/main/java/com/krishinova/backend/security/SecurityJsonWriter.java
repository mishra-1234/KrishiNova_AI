package com.krishinova.backend.security;

import com.krishinova.backend.dto.response.ErrorResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

final class SecurityJsonWriter {

    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder().build();

    private SecurityJsonWriter() {
    }

    static void writeError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        OBJECT_MAPPER.writeValue(response.getOutputStream(), new ErrorResponse(message));
    }
}
