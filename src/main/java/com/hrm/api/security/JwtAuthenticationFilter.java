package com.hrm.api.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.SignatureException;
import io.jsonwebtoken.UnsupportedJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Chay 1 LAN cho MOI request (OncePerRequestFilter), dat TRUOC UsernamePasswordAuthenticationFilter
 * trong chuoi filter cua Spring Security.
 *
 * Nhiem vu: doc token tu Header "Authorization: Bearer <token>", validate, roi neu hop le,
 * TU DAT san "nguoi dang dang nhap la ai" vao SecurityContextHolder.
 *
 * Neu token LOI (het han, sai chu ky, sai dinh dang...), filter se KHONG tu tra loi Client
 * ngay tai day - thay vao do, no ghi LY DO CU THE vao request attribute "jwt_exception" roi
 * cho request di tiep. Vi khong co Authentication nao duoc set, authorizeHttpRequests(...) se
 * chan lai, va JwtAuthenticationEntryPoint.commence() se doc lai attribute nay de tra JSON
 * loi chi tiet ve cho Client - day la ly do 2 class nay LUON di doi voi nhau.
 *
 * KHONG dung @Component o day - vi neu de Spring tu quet thanh Bean, Spring Boot se VO TINH
 * dang ky no nhu 1 Servlet Filter TOAN CUC (chay 2 lan). Filter duoc KHOI TAO THU CONG
 * trong SecurityConfig thay vi de @Component tu dong quet.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtProvider jwtProvider;
    private final UserDetailServiceCustom userDetailServiceCustom;

    public JwtAuthenticationFilter(JwtProvider jwtProvider, UserDetailServiceCustom userDetailServiceCustom) {
        this.jwtProvider = jwtProvider;
        this.userDetailServiceCustom = userDetailServiceCustom;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                     @NonNull HttpServletResponse response,
                                     @NonNull FilterChain filterChain) throws ServletException, IOException {
        String token = getTokenFromRequest(request);

        if (StringUtils.hasText(token)) {
            try {
                // getUsernameFromToken() ben trong goi parseClaimsJws(token) - buoc nay se
                // TU DONG kiem tra ca chu ky lan han su dung, va NEM RA exception cu the
                // neu co van de, thay vi tra ve true/false chung chung.
                String username = jwtProvider.getUsernameFromToken(token);

                UserPrincipal userPrincipal = (UserPrincipal) userDetailServiceCustom.loadUserByUsername(username);

                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        userPrincipal, null, userPrincipal.getAuthorities());
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContextHolder.getContext().setAuthentication(authentication);

            } catch (ExpiredJwtException ex) {
                request.setAttribute("jwt_exception", "Token expired");
            } catch (MalformedJwtException ex) {
                request.setAttribute("jwt_exception", "Invalid token format");
            } catch (SignatureException ex) {
                request.setAttribute("jwt_exception", "Invalid signature");
            } catch (UnsupportedJwtException ex) {
                request.setAttribute("jwt_exception", "Unsupported token");
            } catch (Exception ex) {
                request.setAttribute("jwt_exception", "Invalid token");
            }
        }
        // Neu KHONG co token nao ca -> khong set attribute gi - EntryPoint van tra ve
        // thong bao chung "Token khong hop le hoac da het han" (khong co "reason" cu the).

        filterChain.doFilter(request, response);
    }

    /** Tach token tu header "Authorization: Bearer <token>" - tra ve null neu khong dung dinh dang */
    private String getTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
