package com.hrm.api.config;

import com.hrm.api.model.User;
import com.hrm.api.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Tao san 1 tai khoan mau de test dang nhap, chi chay khi bang "users" dang rong.
 * Password luon duoc ma hoa bang PasswordEncoder (BCrypt) truoc khi luu - KHONG BAO GIO
 * luu chuoi "123456" truc tiep vao DB.
 */
@Component
public class UserSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            User admin = new User("admin", passwordEncoder.encode("123456"), "ADMIN");
            User user = new User("user01", passwordEncoder.encode("123456"), "USER");
            userRepository.save(admin);
            userRepository.save(user);
        }
    }
}
