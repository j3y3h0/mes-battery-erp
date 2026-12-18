package com.batteryerp.erp.common.security;

import com.batteryerp.erp.common.error.ErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

@Component
public class SecurityErrorWriter {

    public void write(HttpServletResponse response, ErrorCode code) throws IOException {
        response.setStatus(code.status().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter()
                .write("{\"success\":false,\"data\":null,\"error\":{\"code\":\""
                        + code.code()
                        + "\",\"message\":\""
                        + code.message()
                        + "\"}}");
    }
}
