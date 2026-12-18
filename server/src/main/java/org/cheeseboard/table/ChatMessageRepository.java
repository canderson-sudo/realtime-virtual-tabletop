package org.cheeseboard.table;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    // The newest 100 for one campaign, newest first
    List<ChatMessage> findTop100ByCampaignIdOrderByIdDesc(Long campaignId);
}
