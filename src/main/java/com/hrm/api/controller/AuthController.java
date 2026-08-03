package com.hrm.api.controller;

import com.hrm.api.dto.LoginRequest;
import com.hrm.api.dto.LoginResponse;
import com.hrm.api.security.JwtProvider;
import com.hrm.api.security.UserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Controller cho nhom "/api/v1/auth/**" - da duoc permitAll trong SecurityConfig,
 * nen goi KHONG can xac thuc truoc, ke ca sau khi da khoa toan bo he thong.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtProvider jwtProvider;

    public AuthController(AuthenticationManager authenticationManager, JwtProvider jwtProvider) {
        this.authenticationManager = authenticationManager;
        this.jwtProvider = jwtProvider;
    }

    // GET /api/v1/auth/ping - dung de test nhanh permitAll co hoat dong hay khong
    @GetMapping("/ping")
    public String ping() {
        return "Public OK - khong can dang nhap van goi duoc endpoint nay";
    }

    // POST /api/v1/auth/login - xac thuc username/password, tra ve JWT
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        try {
            // Buoc 1: nho AuthenticationManager xac thuc - no se tu goi
            // UserDetailServiceCustom.loadUserByUsername(...) roi so sanh password (BCrypt)
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );

            // Buoc 2: xac thuc thanh cong -> lay UserPrincipal that su dang dang nhap
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();

            // Buoc 3: goi JwtProvider de sinh token, thay vi tra ve String thong bao nhu truoc
            String token = jwtProvider.generateToken(userPrincipal);

            LoginResponse response = new LoginResponse(token, userPrincipal.getUsername());
            return ResponseEntity.ok(response);

        } catch (BadCredentialsException ex) {
            // Sai username/password -> tra ve 401 kem thong bao ro rang, khong lo chi tiet he thong
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Sai username hoac password"));
        }
    }
}
