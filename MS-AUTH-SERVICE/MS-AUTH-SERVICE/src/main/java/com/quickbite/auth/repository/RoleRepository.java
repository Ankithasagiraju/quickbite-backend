package com.quickbite.auth.repository;

import com.quickbite.auth.entity.Role;
import com.quickbite.auth.entity.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName name);
}
