package com.hrm.api.security;

import com.hrm.api.model.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

/**
 * "Nguoi phien dich" giua Entity User (cau truc DB cua rieng minh) va Spring Security.
 * Spring Security khong hieu class User cua minh la gi, nen phai boc no lai
 * thanh UserPrincipal - class NAY moi la thu AuthenticationManager thuc su lam viec cung.
 */
public class UserPrincipal implements UserDetails {

    private final User user;
    private final Collection<? extends GrantedAuthority> authorities;

    public UserPrincipal(User user, Collection<? extends GrantedAuthority> authorities) {
        this.user = user;
        this.authorities = authorities;
    }

    /**
     * Ham tien ich: tu dong xay dung danh sach quyen (authorities) tu truong "role"
     * cua User (vd: "ADMIN" -> quyen "ROLE_ADMIN").
     * Se duoc UserDetailsService (buoc tiep theo) goi de tao UserPrincipal.
     */
    public static UserPrincipal create(User user) {
        Collection<GrantedAuthority> authorities =
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + user.getRole()));
        return new UserPrincipal(user, authorities);
    }

    public User getUser() {
        return user;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return user.getPassword(); // chuoi da ma hoa BCrypt - Spring Security tu so sanh, khong can lam gi them
    }

    @Override
    public String getUsername() {
        return user.getUsername();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true; // demo: khong quan ly het han tai khoan
    }

    @Override
    public boolean isAccountNonLocked() {
        return true; // demo: khong quan ly khoa tai khoan
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true; // demo: khong quan ly het han mat khau
    }

    @Override
    public boolean isEnabled() {
        return user.isEnabled(); // lay tu truong "enabled" that su trong DB
    }
}
