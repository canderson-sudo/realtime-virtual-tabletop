package org.cheeseboard.scene;

import java.util.List;
import java.util.UUID;

/** The shapes of JSON the browser receives about scenes and tokens. */
public final class SceneViews {

    private SceneViews() {}

    public record SceneView(Long id, String name, UUID mapAssetId, int width, int height,
            int gridSize, int gridOffsetX, int gridOffsetY, List<TokenView> tokens) {

        static SceneView of(Scene s, List<TokenView> tokens) {
            return new SceneView(s.getId(), s.getName(), s.getMapAssetId(), s.getWidth(), s.getHeight(),
                    s.getGridSize(), s.getGridOffsetX(), s.getGridOffsetY(), tokens);
        }
    }

    public record TokenView(Long id, String name, double x, double y, int size, String color,
            UUID imageAssetId, Long ownerUserId, Layer layer, int hpMax, int hpCurrent, String conditions) {

        static TokenView of(Token t) {
            return new TokenView(t.getId(), t.getName(), t.getX(), t.getY(), t.getSize(), t.getColor(),
                    t.getImageAssetId(), t.getOwnerUserId(), t.getLayer(), t.getHpMax(), t.getHpCurrent(),
                    t.getConditions());
        }
    }

    /** "upsert" = add or replace this token; "remove" = take token id away. */
    public record TokenEvent(String type, Long id, TokenView token) {

        static TokenEvent upsert(Token t) {
            return new TokenEvent("upsert", t.getId(), TokenView.of(t));
        }

        static TokenEvent remove(Long id) {
            return new TokenEvent("remove", id, null);
        }
    }

    public record PingOut(String name, double x, double y) {}
}
