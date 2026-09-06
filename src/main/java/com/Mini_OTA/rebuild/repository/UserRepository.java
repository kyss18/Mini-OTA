package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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
    // Pagination is applied in-memory here because the query fetch-joins u.roles
    // (Hibernate can't push LIMIT/OFFSET to SQL with a fetch-joined collection) —
    // acceptable at this table size, worth revisiting if it grows large.
    @Query(
            value = "select distinct u from User u join fetch u.roles r where u.id in (" +
                    "select u2.id from User u2 join u2.roles r2 " +
                    "group by u2.id having min(r2.level) > :level)",
            countQuery = "select count(distinct u) from User u join u.roles r where u.id in (" +
                    "select u2.id from User u2 join u2.roles r2 " +
                    "group by u2.id having min(r2.level) > :level)"
    )
    Page<User> findAllByEffectiveRoleLevelGreaterThan(@Param("level") Integer level, Pageable pageable);
}

