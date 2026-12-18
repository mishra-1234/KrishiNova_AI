package com.krishinova.backend.repository;

import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    long countByRole(Role role);

    long countByActiveTrue();

    List<User> findAllByOrderByCreatedAtDesc();
}
