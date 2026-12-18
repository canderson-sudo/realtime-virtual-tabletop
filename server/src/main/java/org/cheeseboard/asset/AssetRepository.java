package org.cheeseboard.asset;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public interface AssetRepository extends JpaRepository<Asset, UUID> {

    /**
     * Checks that a picture exists, belongs to this campaign and is the right kind.
     * Used before a scene or token is allowed to point at it.
     */
    default Asset require(Long campaignId, UUID assetId, AssetKind kind) {
        return findById(assetId)
                .filter(a -> a.getCampaignId().equals(campaignId) && a.getKind() == kind)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "unknown picture"));
    }
}
