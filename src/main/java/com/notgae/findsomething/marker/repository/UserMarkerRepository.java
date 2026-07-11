package com.notgae.findsomething.marker.repository;

import com.notgae.findsomething.marker.entity.UserMarker;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserMarkerRepository extends JpaRepository<UserMarker, Long> {
    @Query("SELECT DISTINCT m FROM UserMarker m " +
            "JOIN FETCH m.user " +
            "LEFT JOIN FETCH m.images " +
            "WHERE m.user.id = :userId AND m.isDeleted = false")
    List<UserMarker> findByUserId(@Param("userId") Long userId);

    @Query("SELECT DISTINCT m FROM UserMarker m " +
            "JOIN FETCH m.user " +
            "LEFT JOIN FETCH m.images " +
            "WHERE m.id = :markerId " +
            "AND m.isDeleted = false " +
            "AND m.status = ACTIVE")
    Optional<UserMarker> findActiveMarkerDetail(@Param("markerId") Long markerId);
}
