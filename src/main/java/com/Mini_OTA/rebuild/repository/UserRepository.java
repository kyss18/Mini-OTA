package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User> findByEmail(String email);
    Optional<User> findByRefreshTokenAndEmail(String ref, String email);
    boolean existsByEmail(String email);
    @Query("select u from User u left join fetch u.roles roles left join fetch roles.permissions where u.email=:email")
    Optional<User> findByEmailGetPermission(String email);
    @Query("select u from User u left join fetch u.roles roles where u.id=:id")
    Optional<User> updateUserALL(Long id);
}

