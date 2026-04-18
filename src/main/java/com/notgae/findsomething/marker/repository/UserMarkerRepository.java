package com.notgae.findsomething.marker.repository;

import com.notgae.findsomething.marker.entity.UserMarker;
import org.apache.catalina.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserMarkerRepository extends JpaRepository<UserMarker, Long> {
    @Query("SELECT DISTINCT m FROM UserMarker m " +
            "JOIN FETCH m.user " +
            "LEFT JOIN FETCH m.images " +
            "WHERE m.user.id = :userId AND m.isDeleted = false")
    List<UserMarker> findByUserId(@Param("userId") Long userId);
}
