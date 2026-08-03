package com.hrm.api.config;

import com.hrm.api.security.JwtAuthenticationEntryPoint;
import com.hrm.api.security.JwtAuthenticationFilter;
import com.hrm.api.security.JwtProvider;
import com.hrm.api.security.UserDetailServiceCustom;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Cau hinh Spring Security cho REST API, xac thuc bang JWT:
 * - Tat Form Login va tat httpBasic - khong dung 2 co che nay nua, chuyen han sang JWT.
 * - Tat CSRF - REST API khong dung session/cookie nen khong can token CSRF.
 * - STATELESS - khong luu Session phia Server; MOI request phai tu mang theo JWT, dung
 *   tinh than "stateless" chuan cua REST API.
 * - Dang ky JwtAuthenticationFilter chay TRUOC UsernamePasswordAuthenticationFilter,
 *   de request duoc "danh dau da dang nhap" (neu co token hop le) truoc khi Spring Security
 *   kiem tra authorizeHttpRequests(...).
 * - Public hoa /api/v1/auth/** (dang ky/dang nhap phai goi duoc ma chua can xac thuc).
 * - Con lai TAT CA request khac deu phai xac thuc (co JWT hop le).
 */
@Configuration
public class SecurityConfig {

    private final JwtProvider jwtProvider;
    private final UserDetailServiceCustom userDetailServiceCustom;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    public SecurityConfig(JwtProvider jwtProvider,
                           UserDetailServiceCustom userDetailServiceCustom,
                           JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint) {
        this.jwtProvider = jwtProvider;
        this.userDetailServiceCustom = userDetailServiceCustom;
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Expose AuthenticationManager thanh Bean de AuthController co the inject va
     * goi authenticate(...) truc tiep trong API /login.
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * Khoi tao JwtAuthenticationFilter THU CONG (khong dung @Component) va truyen thang
     * cac dependency can thiet - xem giai thich chi tiet trong JwtAuthenticationFilter.java.
     */
    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter() {
        return new JwtAuthenticationFilter(jwtProvider, userDetailServiceCustom);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable) // da chuyen han sang JWT, khong dung Basic Auth nua

                // Khong tao/luu HttpSession - moi request phai tu xac thuc lai bang JWT rieng no
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // Dang ky JwtAuthenticationEntryPoint - duoc goi den moi khi request CHUA
                // xac thuc (hoac token loi) co gang vao endpoint yeu cau dang nhap.
                // Neu KHONG khai bao dong nay, Spring Security se dung entry point mac dinh,
                // tra ve body TRONG hoac 403 kho hieu thay vi JSON message ro rang.
                .exceptionHandling(ex -> ex.authenticationEntryPoint(jwtAuthenticationEntryPoint))

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .anyRequest().authenticated()
                )

                // Dang ky filter JWT, bat buoc chay TRUOC UsernamePasswordAuthenticationFilter
                .addFilterBefore(jwtAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
