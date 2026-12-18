package org.cheeseboard.scene;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TokenRepository extends JpaRepository<Token, Long> {

    List<Token> findBySceneIdOrderById(Long sceneId);
}
