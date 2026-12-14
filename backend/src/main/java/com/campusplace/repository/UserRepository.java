package com.campusplace.repository;

import com.campusplace.domain.entity.User;
import com.campusplace.domain.enums.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRole_Name(RoleName roleName);
    long countByIsActiveTrue();
}
