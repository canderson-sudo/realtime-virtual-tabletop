package org.cheeseboard.campaign;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MembershipRepository extends JpaRepository<Membership, Long> {

    List<Membership> findByUserId(Long userId);

    List<Membership> findByCampaignId(Long campaignId);

    Optional<Membership> findByCampaignIdAndUserId(Long campaignId, Long userId);
}
