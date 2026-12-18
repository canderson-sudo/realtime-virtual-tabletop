package org.cheeseboard.account;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Spring writes the SQL for these methods from their names. */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);
}
