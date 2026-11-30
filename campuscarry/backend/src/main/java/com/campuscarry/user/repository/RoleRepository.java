package com.campuscarry.user.repository;

import com.campuscarry.user.entity.Role;
import com.campuscarry.user.entity.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Integer> {

    Optional<Role> findByName(RoleName name);
}
