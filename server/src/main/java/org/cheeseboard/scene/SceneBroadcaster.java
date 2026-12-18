package org.cheeseboard.scene;

import org.cheeseboard.scene.SceneViews.SceneView;
import org.cheeseboard.scene.SceneViews.TokenEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * Sends scene and token changes to everyone at the table.
 *   /topic/campaigns/{id}/tokens     players: only tokens they may see
 *   /topic/campaigns/{id}/gm-tokens  the GM: every token (SubscriptionGuard lets only GMs in)
 */
@Component
public class SceneBroadcaster {

    private final SimpMessagingTemplate messaging;

    public SceneBroadcaster(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    public void sceneChanged(Long campaignId, SceneView scene) {
        messaging.convertAndSend("/topic/campaigns/" + campaignId + "/scene", scene);
    }

    public void tokenChanged(Long campaignId, Token token) {
        messaging.convertAndSend(gmTopic(campaignId), TokenEvent.upsert(token));
        // Hidden tokens are sent to players as "remove", so one that was just hidden disappears for them
        TokenEvent forPlayers = token.getLayer() == Layer.TOKENS
                ? TokenEvent.upsert(token)
                : TokenEvent.remove(token.getId());
        messaging.convertAndSend(playerTopic(campaignId), forPlayers);
    }

    public void tokenDeleted(Long campaignId, Long tokenId) {
        messaging.convertAndSend(gmTopic(campaignId), TokenEvent.remove(tokenId));
        messaging.convertAndSend(playerTopic(campaignId), TokenEvent.remove(tokenId));
    }

    private static String playerTopic(Long campaignId) {
        return "/topic/campaigns/" + campaignId + "/tokens";
    }

    private static String gmTopic(Long campaignId) {
        return "/topic/campaigns/" + campaignId + "/gm-tokens";
    }
}
