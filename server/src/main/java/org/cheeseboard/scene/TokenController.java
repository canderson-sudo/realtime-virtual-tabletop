package org.cheeseboard.scene;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.cheeseboard.account.CurrentUser;
import org.cheeseboard.account.User;
import org.cheeseboard.asset.AssetKind;
import org.cheeseboard.asset.AssetRepository;
import org.cheeseboard.campaign.CampaignAccess;
import org.cheeseboard.campaign.MembershipRepository;
import org.cheeseboard.campaign.Role;
import org.cheeseboard.scene.SceneViews.PingOut;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

/** Live token actions. Each one: check permission, save, tell everyone. */
@Controller
public class TokenController {

    public record TokenDetails(String name, int size, String color, UUID imageAssetId, Long ownerUserId,
            Layer layer) {}
    public record CreateToken(double x, double y, TokenDetails details) {}
    public record MoveToken(Long tokenId, double x, double y) {}
    public record UpdateToken(Long tokenId, TokenDetails details) {}
    public record TokenStats(Long tokenId, int hpMax, int hpCurrent, String conditions) {}
    public record DeleteToken(Long tokenId) {}
    public record Ping(double x, double y) {}

    private final SceneRepository scenes;
    private final TokenRepository tokens;
    private final AssetRepository assets;
    private final MembershipRepository memberships;
    private final CampaignAccess access;
    private final CurrentUser currentUser;
    private final SceneBroadcaster broadcaster;

    public TokenController(SceneRepository scenes, TokenRepository tokens, AssetRepository assets,
            MembershipRepository memberships, CampaignAccess access, CurrentUser currentUser,
            SceneBroadcaster broadcaster) {
        this.scenes = scenes;
        this.tokens = tokens;
        this.assets = assets;
        this.memberships = memberships;
        this.access = access;
        this.currentUser = currentUser;
        this.broadcaster = broadcaster;
    }

    @MessageMapping("/campaigns/{id}/tokens/create")
    @Transactional
    public void create(@DestinationVariable Long id, CreateToken in, Principal principal) {
        access.requireGm(id, currentUser.of(principal));
        Scene scene = scenes.forCampaign(id);
        Token token = new Token(scene.getId(), clamp(in.x(), scene.getWidth()), clamp(in.y(), scene.getHeight()));
        applyDetails(id, token, in.details());
        tokens.save(token);
        broadcaster.tokenChanged(id, token);
    }

    @MessageMapping("/campaigns/{id}/tokens/move")
    @Transactional
    public void move(@DestinationVariable Long id, MoveToken in, Principal principal) {
        User me = currentUser.of(principal);
        Role role = access.roleIn(id, me);
        Scene scene = scenes.forCampaign(id);
        Token token = tokenIn(scene, in.tokenId());
        boolean mine = me.getId().equals(token.getOwnerUserId()) && token.getLayer() == Layer.TOKENS;
        if (role != Role.GM && !mine) {
            throw new IllegalArgumentException("that isn't your token");
        }
        token.moveTo(clamp(in.x(), scene.getWidth()), clamp(in.y(), scene.getHeight()));
        broadcaster.tokenChanged(id, token);
    }

    @MessageMapping("/campaigns/{id}/tokens/update")
    @Transactional
    public void update(@DestinationVariable Long id, UpdateToken in, Principal principal) {
        access.requireGm(id, currentUser.of(principal));
        Token token = tokenIn(scenes.forCampaign(id), in.tokenId());
        applyDetails(id, token, in.details());
        broadcaster.tokenChanged(id, token);
    }

    /** Hit points and conditions. Only the GM touches these; everyone sees the result. */
    @MessageMapping("/campaigns/{id}/tokens/stats")
    @Transactional
    public void stats(@DestinationVariable Long id, TokenStats in, Principal principal) {
        access.requireGm(id, currentUser.of(principal));
        Token token = tokenIn(scenes.forCampaign(id), in.tokenId());
        token.setStats(in.hpMax(), in.hpCurrent(), cleanConditions(in.conditions()));
        broadcaster.tokenChanged(id, token);
    }

    @MessageMapping("/campaigns/{id}/tokens/delete")
    @Transactional
    public void delete(@DestinationVariable Long id, DeleteToken in, Principal principal) {
        access.requireGm(id, currentUser.of(principal));
        Token token = tokenIn(scenes.forCampaign(id), in.tokenId());
        tokens.delete(token);
        broadcaster.tokenDeleted(id, token.getId());
    }

    /** "Look here!" A ring that flashes on everyone's map. Not saved anywhere. */
    @MessageMapping("/campaigns/{id}/ping")
    @SendTo("/topic/campaigns/{id}/pings")
    public PingOut ping(@DestinationVariable Long id, Ping in, Principal principal) {
        User me = currentUser.of(principal);
        access.roleIn(id, me);
        return new PingOut(me.getDisplayName(), in.x(), in.y());
    }

    /** Checks the GM's token settings, then copies them onto the token. */
    private void applyDetails(Long campaignId, Token token, TokenDetails d) {
        String name = d.name() == null ? "" : d.name().strip();
        if (name.isEmpty() || name.length() > 40) {
            throw new IllegalArgumentException("token names must be 1-40 characters");
        }
        if (d.size() < 1 || d.size() > 6) {
            throw new IllegalArgumentException("token size must be 1-6 squares");
        }
        if (d.color() == null || !d.color().matches("#[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException("color must look like #ff8800");
        }
        if (d.imageAssetId() != null) {
            assets.require(campaignId, d.imageAssetId(), AssetKind.TOKEN);
        }
        if (d.ownerUserId() != null && memberships.findByCampaignIdAndUserId(campaignId, d.ownerUserId()).isEmpty()) {
            throw new IllegalArgumentException("the owner must be in this campaign");
        }
        Layer layer = d.layer() == null ? Layer.TOKENS : d.layer();
        token.setDetails(name, d.size(), d.color(), d.imageAssetId(), d.ownerUserId(), layer);
    }

    /** "poisoned, frightened" -> "poisoned,frightened": trimmed, de-duplicated, max 8. */
    private static String cleanConditions(String raw) {
        List<String> clean = new ArrayList<>();
        if (raw != null) {
            for (String part : raw.split(",")) {
                String p = part.strip();
                if (p.isEmpty() || clean.contains(p)) continue;
                if (p.length() > 24) throw new IllegalArgumentException("conditions must be 24 characters or fewer");
                clean.add(p);
                if (clean.size() > 8) throw new IllegalArgumentException("at most 8 conditions");
            }
        }
        return String.join(",", clean);
    }

    /** Finds a token, making sure it really is on this campaign's scene. */
    private Token tokenIn(Scene scene, Long tokenId) {
        return tokens.findById(tokenId == null ? -1 : tokenId)
                .filter(t -> t.getSceneId().equals(scene.getId()))
                .orElseThrow(() -> new IllegalArgumentException("no such token"));
    }

    /** Keeps a position on the map: never below 0 or past the edge. */
    private static double clamp(double value, int max) {
        if (Double.isNaN(value)) return 0;
        return Math.max(0, Math.min(max, value));
    }
}
