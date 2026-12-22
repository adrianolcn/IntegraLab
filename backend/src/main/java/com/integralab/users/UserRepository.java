package com.integralab.users;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);

    @Query("select count(u) > 0 from User u where lower(u.email) = :normalizedEmail")
    boolean existsByNormalizedEmail(String normalizedEmail);

    static String normalizeEmail(String email) {
        return email.toLowerCase(Locale.ROOT);
    }

    /**
     * Finds an account by an email typed by the user, ignoring letter case. The exact spelling
     * comes first to keep older accounts that differ only by case reachable.
     */
    default Optional<User> findByTypedEmail(String email) {
        return findByEmail(email).or(() -> findByEmail(normalizeEmail(email)));
    }

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(UUID id);
}
