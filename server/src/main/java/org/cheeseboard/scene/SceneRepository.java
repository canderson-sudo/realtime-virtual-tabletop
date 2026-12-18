package org.cheeseboard.scene;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SceneRepository extends JpaRepository<Scene, Long> {

    Optional<Scene> findFirstByCampaignIdOrderById(Long campaignId);

    /** The campaign's scene, made on the spot the first time anyone asks. */
    default Scene forCampaign(Long campaignId) {
        return findFirstByCampaignIdOrderById(campaignId)
                .orElseGet(() -> save(new Scene(campaignId, "Scene 1")));
    }
}
