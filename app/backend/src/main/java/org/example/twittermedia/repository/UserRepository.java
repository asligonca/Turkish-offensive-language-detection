package org.example.twittermedia.repository;

import org.example.twittermedia.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByUsername(String username);
    boolean existsByEmail(String email);
    boolean existsByUsername(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByProviderAndProviderId(String provider, String providerId);

    @Query("SELECT u FROM User u WHERE u.enabled = true AND (LOWER(u.username) LIKE LOWER(CONCAT('%', :query, '%')) ESCAPE '\\' " +
           "OR LOWER(u.displayName) LIKE LOWER(CONCAT('%', :query, '%')) ESCAPE '\\')")
    List<User> searchUsers(@Param("query") String query);

    @Query(value = "SELECT TOP (:limit) * FROM users WHERE id != :userId ORDER BY NEWID()", nativeQuery = true)
    List<User> findRandomUsersExcluding(@Param("userId") Long userId, @Param("limit") int limit);


}