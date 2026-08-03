package com.hrm.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Duoc Spring Security goi den MOI KHI mot request CHUA xac thuc (hoac xac thuc that bai)
 * co gang truy cap 1 endpoint yeu cau dang nhap.
 *
 * Neu KHONG co class nay, Spring Security se tra ve 401/403 voi body TRONG hoac trang loi
 * mac dinh kho hieu - Frontend khong biet chinh xac ly do de hien thi cho nguoi dung.
 *
 * KHONG can canh giac "dang ky Filter 2 lan" nhu JwtAuthenticationFilter, vi day chi la
 * 1 Bean thuong (implements AuthenticationEntryPoint, KHONG phai Servlet Filter), nen
 * @Component o day hoan toan an toan.
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void commence(HttpServletRequest request,
                          HttpServletResponse response,
                          AuthenticationException authException) throws IOException {

        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // 401

        // JwtAuthenticationFilter (neu bat duoc ExpiredJwtException/MalformedJwtException...)
        // se ghi ly do cu the vao request attribute "jwt_exception" TRUOC KHI request toi day.
        // Neu khong co (vd don gian la KHONG gui Token nao ca) thi bo qua field nay.
        String reason = (String) request.getAttribute("jwt_exception");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", HttpServletResponse.SC_UNAUTHORIZED);
        body.put("error", "Unauthorized");
        body.put("message", "Unauthorized: Token khong hop le hoac da het han");
        if (reason != null) {
            body.put("reason", reason); // vd: "Token expired", "Invalid signature"
        }
        body.put("path", request.getRequestURI());

        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
