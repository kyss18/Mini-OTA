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
    @Query("select u from User u left join fetch u.roleEntity r left join fetch r.permissions where u.email=:email")
    Optional<User> findByEmailGetPermission(String email);
    @Query("select u from User u left join fetch u.roleEntity r where u.id=:id")
    Optional<User> updateUserALL(Long id);
    // Đơn giản hoá hẳn sau khi User.roleEntity đổi từ Set<Role> (ManyToMany)
    // sang Role (ManyToOne thật, 1 user chỉ 1 role) — không còn cần
    // subquery/group-by/having-min để tính "role mạnh nhất" của 1 user nữa
    // (trước đây bắt buộc vì 1 user có thể có NHIỀU role). Fetch join *-to-one
    // (khác *-to-many) không chặn phân trang ở SQL, nên bỏ luôn được cả cách
    // phân trang in-memory cũ.
    @Query(
            value = "select u from User u join fetch u.roleEntity r where r.level > :level",
            countQuery = "select count(u) from User u join u.roleEntity r where r.level > :level"
    )
    Page<User> findAllByEffectiveRoleLevelGreaterThan(@Param("level") Integer level, Pageable pageable);
}

