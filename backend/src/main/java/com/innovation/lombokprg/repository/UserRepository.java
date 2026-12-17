package com.innovation.lombokprg.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.innovation.lombokprg.model.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    List<User> findByRole(String role);

    long countByRole(String role);

    // All accounts assigned to a particular hospital.
    List<User> findByAssignedHospital_Id(Long hospitalId);
}