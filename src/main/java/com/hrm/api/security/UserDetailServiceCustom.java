package com.hrm.api.security;

import com.hrm.api.model.User;
import com.hrm.api.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * "Nguoi chi duong" cho Spring Security: khi co request dang nhap,
 * AuthenticationManager se tu dong goi loadUserByUsername(...) cua class nay
 * (vi day la Bean UserDetailsService DUY NHAT trong context) de biet
 * user ton tai hay khong, mat khau da ma hoa la gi, va co quyen gi.
 */
@Service
public class UserDetailServiceCustom implements UserDetailsService {

    private final UserRepository userRepository;

    // Tiem UserRepository qua constructor (khuyen nghi hon @Autowired truc tiep vao field)
    public UserDetailServiceCustom(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Tim user trong DB theo username Client gui len luc dang nhap
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Khong tim thay user voi username: " + username));

        // Boc User (du lieu tho tu DB) thanh UserPrincipal (dung chuan UserDetails)
        // - da tu dong mang theo ca thong tin user (username, password, enabled)
        // - lan quyen (authorities) duoc suy ra tu user.getRole()
        return UserPrincipal.create(user);
    }
}
