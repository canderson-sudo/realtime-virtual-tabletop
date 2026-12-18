package org.cheeseboard.scene;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import org.cheeseboard.account.CurrentUser;
import org.cheeseboard.asset.Asset;
import org.cheeseboard.asset.AssetKind;
import org.cheeseboard.asset.AssetRepository;
import org.cheeseboard.campaign.CampaignAccess;
import org.cheeseboard.campaign.Role;
import org.cheeseboard.scene.SceneViews.SceneView;
import org.cheeseboard.scene.SceneViews.TokenView;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SceneController {

    public record MapChoice(@NotNull UUID mapAssetId) {}

    public record GridSettings(
            @Min(20) @Max(300) int gridSize,
            @Min(-300) @Max(300) int gridOffsetX,
            @Min(-300) @Max(300) int gridOffsetY) {}

    private final SceneRepository scenes;
    private final TokenRepository tokens;
    private final AssetRepository assets;
    private final CampaignAccess access;
    private final CurrentUser currentUser;
    private final SceneBroadcaster broadcaster;

    public SceneController(SceneRepository scenes, TokenRepository tokens, AssetRepository assets,
            CampaignAccess access, CurrentUser currentUser, SceneBroadcaster broadcaster) {
        this.scenes = scenes;
        this.tokens = tokens;
        this.assets = assets;
        this.access = access;
        this.currentUser = currentUser;
        this.broadcaster = broadcaster;
    }

    /** The map, grid and every token this person is allowed to see. */
    @GetMapping("/api/campaigns/{id}/scene")
    @Transactional
    public SceneView get(@PathVariable Long id, Principal principal) {
        Role role = access.roleIn(id, currentUser.of(principal));
        Scene scene = scenes.forCampaign(id);
        List<TokenView> visible = tokens.findBySceneIdOrderById(scene.getId()).stream()
                .filter(t -> role == Role.GM || t.getLayer() == Layer.TOKENS)
                .map(TokenView::of)
                .toList();
        return SceneView.of(scene, visible);
    }

    // Map and grid are changed separately, so one can never undo the other
    // (say, a slow map upload finishing after the GM already fixed the grid).

    /** GM picks a new map picture. Everyone's screen updates. */
    @PutMapping("/api/campaigns/{id}/scene/map")
    @Transactional
    public SceneView setMap(@PathVariable Long id, @Valid @RequestBody MapChoice body, Principal principal) {
        access.requireGm(id, currentUser.of(principal));
        Scene scene = scenes.forCampaign(id);
        Asset map = assets.require(id, body.mapAssetId(), AssetKind.MAP);
        scene.setMap(map.getId(), map.getWidth(), map.getHeight());
        return announce(id, scene);
    }

    /** GM lines up the grid with the picture. */
    @PutMapping("/api/campaigns/{id}/scene/grid")
    @Transactional
    public SceneView setGrid(@PathVariable Long id, @Valid @RequestBody GridSettings body, Principal principal) {
        access.requireGm(id, currentUser.of(principal));
        Scene scene = scenes.forCampaign(id);
        scene.setGrid(body.gridSize(), body.gridOffsetX(), body.gridOffsetY());
        return announce(id, scene);
    }

    private SceneView announce(Long campaignId, Scene scene) {
        // tokens aren't included: everyone already has theirs, and players mustn't get the GM's
        SceneView view = SceneView.of(scene, List.of());
        broadcaster.sceneChanged(campaignId, view);
        return view;
    }
}
