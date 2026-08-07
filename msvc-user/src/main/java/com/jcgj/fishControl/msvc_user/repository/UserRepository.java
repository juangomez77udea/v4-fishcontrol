package com.jcgj.fishControl.msvc_user.repository;

import com.jcgj.fishControl.msvc_user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByAuth0Id(String auth0Id);

    Optional<User> findByEmail(String email);

    boolean existsByAuth0Id(String auth0Id);

    boolean existsByEmail(String email);

    @Query(
        value = "SELECT * FROM users " +
                "WHERE (:email IS NULL OR email ILIKE CONCAT('%', :email, '%')) " +
                "AND   (:role  IS NULL OR :role  = ANY(roles))",
        countQuery = "SELECT COUNT(*) FROM users " +
                "WHERE (:email IS NULL OR email ILIKE CONCAT('%', :email, '%')) " +
                "AND   (:role  IS NULL OR :role  = ANY(roles))",
        nativeQuery = true
    )
    Page<User> findByFilters(
            @Param("email") String email,
            @Param("role")  String role,
            Pageable pageable);
}