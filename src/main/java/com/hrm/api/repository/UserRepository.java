package com.hrm.api.repository;

import com.hrm.api.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Dung khi dang nhap: Spring Security se goi ham nay de tim tai khoan
     * theo username ma Client gui len, roi so sanh password da ma hoa.
     */
    Optional<User> findByUsername(String username);
}
