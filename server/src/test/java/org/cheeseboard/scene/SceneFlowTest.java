package org.cheeseboard.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

import org.cheeseboard.asset.WorkerClient;
import org.cheeseboard.scene.SceneViews.SceneView;
import org.cheeseboard.scene.SceneViews.TokenEvent;
import org.cheeseboard.scene.TokenController.CreateToken;
import org.cheeseboard.scene.TokenController.MoveToken;
import org.cheeseboard.scene.TokenController.TokenDetails;
import org.cheeseboard.scene.TokenController.TokenStats;
import org.cheeseboard.support.Browser;
import org.cheeseboard.support.DatabaseTest;
import org.cheeseboard.support.Live;
import org.cheeseboard.table.ChatOut;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SceneFlowTest extends DatabaseTest {

    @LocalServerPort
    int port;

    // A stand-in for the Python worker: every upload "becomes" a 2000x1500 picture
    @MockitoBean
    WorkerClient worker;

    private final List<Live> connections = new ArrayList<>();
    private Browser gm;
    private Browser player;
    private Long playerId;

    @BeforeEach
    void table() {
        when(worker.cleanImage(any(), anyInt())).thenReturn(new WorkerClient.CleanImage(new byte[] {1, 2, 3}, 2000, 1500));
        gm = new Browser(port).signUp("gm", null);
        gm.postJson("/api/campaigns", "{\"name\":\"Test\"}");
        String code = gm.get("/api/campaigns/1").body().replaceAll(".*\"inviteCode\":\"([^\"]+)\".*", "$1");
        player = new Browser(port).signUp("player", code);
        playerId = Long.valueOf(player.get("/api/me").body().replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    @AfterEach
    void hangUp() {
        connections.forEach(Live::close);
    }

    private Live connect(Browser browser) throws Exception {
        Live live = Live.connect(port, browser);
        connections.add(live);
        return live;
    }

    private static TokenDetails details(String name, Long owner, Layer layer) {
        return new TokenDetails(name, 1, "#336699", null, owner, layer);
    }

    @Test
    void gmSetsTheMapAndEveryoneSeesIt() throws Exception {
        BlockingQueue<SceneView> playerScenes = connect(player).listen("/topic/campaigns/1/scene", SceneView.class);

        String asset = gm.upload("/api/campaigns/1/assets?kind=MAP", new byte[] {9, 9}).body();
        String assetId = asset.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");
        assertEquals(200, gm.putJson("/api/campaigns/1/scene/map", "{\"mapAssetId\":\"" + assetId + "\"}").statusCode());
        assertEquals(200, gm.putJson("/api/campaigns/1/scene/grid",
                "{\"gridSize\":100,\"gridOffsetX\":5,\"gridOffsetY\":0}").statusCode());

        SceneView afterMap = playerScenes.poll(5, TimeUnit.SECONDS);
        assertNotNull(afterMap);
        assertEquals(2000, afterMap.width());
        SceneView afterGrid = playerScenes.poll(5, TimeUnit.SECONDS);
        assertEquals(100, afterGrid.gridSize());
        assertEquals(afterMap.mapAssetId(), afterGrid.mapAssetId(), "changing the grid keeps the map");
        assertEquals(200, player.get("/api/assets/" + assetId).statusCode(), "players can load the picture");
    }

    @Test
    void playersCannotUploadOrChangeTheScene() {
        assertEquals(403, player.upload("/api/campaigns/1/assets?kind=MAP", new byte[] {1}).statusCode());
        assertEquals(403, player.putJson("/api/campaigns/1/scene/grid",
                "{\"gridSize\":50,\"gridOffsetX\":0,\"gridOffsetY\":0}").statusCode());
    }

    @Test
    void hiddenTokensNeverReachPlayers() throws Exception {
        BlockingQueue<TokenEvent> playerTokens = connect(player).listen("/topic/campaigns/1/tokens", TokenEvent.class);
        // a player trying to listen in on the GM's channel gets nothing
        BlockingQueue<TokenEvent> sneaky = connect(player).listen("/topic/campaigns/1/gm-tokens", TokenEvent.class);
        Live gmLive = connect(gm);
        BlockingQueue<TokenEvent> gmTokens = gmLive.listen("/topic/campaigns/1/gm-tokens", TokenEvent.class);

        gmLive.send("/app/campaigns/1/tokens/create", new CreateToken(100, 100, details("Ambush", null, Layer.GM)));

        TokenEvent forGm = gmTokens.poll(5, TimeUnit.SECONDS);
        assertNotNull(forGm);
        assertEquals("Ambush", forGm.token().name());
        TokenEvent forPlayer = playerTokens.poll(2, TimeUnit.SECONDS);
        assertEquals("remove", forPlayer.type(), "players only learn 'nothing to see here'");
        assertNull(forPlayer.token());
        assertNull(sneaky.poll(1, TimeUnit.SECONDS));
        assertFalse(player.get("/api/campaigns/1/scene").body().contains("Ambush"));
        assertTrue(gm.get("/api/campaigns/1/scene").body().contains("Ambush"));
    }

    @Test
    void playersMoveOnlyTheirOwnTokens() throws Exception {
        Live gmLive = connect(gm);
        BlockingQueue<TokenEvent> gmTokens = gmLive.listen("/topic/campaigns/1/gm-tokens", TokenEvent.class);
        gmLive.send("/app/campaigns/1/tokens/create", new CreateToken(35, 35, details("Ana", playerId, Layer.TOKENS)));
        gmLive.send("/app/campaigns/1/tokens/create", new CreateToken(105, 35, details("Goblin", null, Layer.TOKENS)));
        Long anaId = gmTokens.poll(5, TimeUnit.SECONDS).id();
        Long goblinId = gmTokens.poll(5, TimeUnit.SECONDS).id();

        Live playerLive = connect(player);
        BlockingQueue<TokenEvent> playerTokens = playerLive.listen("/topic/campaigns/1/tokens", TokenEvent.class);
        BlockingQueue<ChatOut> errors = playerLive.listen("/user/queue/errors", ChatOut.class);

        playerLive.send("/app/campaigns/1/tokens/move", new MoveToken(anaId, 245, 175));
        TokenEvent moved = playerTokens.poll(5, TimeUnit.SECONDS);
        assertEquals(245, moved.token().x());

        playerLive.send("/app/campaigns/1/tokens/move", new MoveToken(goblinId, 0, 0));
        ChatOut error = errors.poll(5, TimeUnit.SECONDS);
        assertNotNull(error);
        assertTrue(error.text().contains("isn't your token"));

        // moving off the map gets pulled back to the edge
        playerLive.send("/app/campaigns/1/tokens/move", new MoveToken(anaId, 99999, -50));
        TokenEvent clamped = playerTokens.poll(5, TimeUnit.SECONDS);
        assertEquals(1400, clamped.token().x());
        assertEquals(0, clamped.token().y());
    }

    @Test
    void gmSetsHitPointsAndPlayersSeeThem() throws Exception {
        Live gmLive = connect(gm);
        BlockingQueue<TokenEvent> gmTokens = gmLive.listen("/topic/campaigns/1/gm-tokens", TokenEvent.class);
        Live playerLive = connect(player);
        BlockingQueue<TokenEvent> playerTokens = playerLive.listen("/topic/campaigns/1/tokens", TokenEvent.class);

        gmLive.send("/app/campaigns/1/tokens/create", new CreateToken(100, 100, details("Goblin", null, Layer.TOKENS)));
        Long goblinId = gmTokens.poll(5, TimeUnit.SECONDS).id();
        playerTokens.poll(5, TimeUnit.SECONDS); // the create echo, now out of the way

        gmLive.send("/app/campaigns/1/tokens/stats", new TokenStats(goblinId, 10, 10, ""));
        TokenEvent set = playerTokens.poll(5, TimeUnit.SECONDS);
        assertEquals(10, set.token().hpMax());
        assertEquals(10, set.token().hpCurrent());

        // current HP is clamped to 0..max
        gmLive.send("/app/campaigns/1/tokens/stats", new TokenStats(goblinId, 10, -5, ""));
        assertEquals(0, playerTokens.poll(5, TimeUnit.SECONDS).token().hpCurrent());
        gmLive.send("/app/campaigns/1/tokens/stats", new TokenStats(goblinId, 10, 99, ""));
        assertEquals(10, playerTokens.poll(5, TimeUnit.SECONDS).token().hpCurrent());

        // conditions are trimmed, de-duplicated, and reach players
        gmLive.send("/app/campaigns/1/tokens/stats", new TokenStats(goblinId, 10, 7, " poisoned, poisoned,frightened "));
        assertEquals("poisoned,frightened", playerTokens.poll(5, TimeUnit.SECONDS).token().conditions());
    }

    @Test
    void statsAreGmOnlyAndConditionsAreCapped() throws Exception {
        Live gmLive = connect(gm);
        BlockingQueue<TokenEvent> gmTokens = gmLive.listen("/topic/campaigns/1/gm-tokens", TokenEvent.class);
        BlockingQueue<ChatOut> gmErrors = gmLive.listen("/user/queue/errors", ChatOut.class);
        Live playerLive = connect(player);
        BlockingQueue<ChatOut> playerErrors = playerLive.listen("/user/queue/errors", ChatOut.class);

        gmLive.send("/app/campaigns/1/tokens/create", new CreateToken(100, 100, details("Goblin", null, Layer.TOKENS)));
        Long goblinId = gmTokens.poll(5, TimeUnit.SECONDS).id();

        playerLive.send("/app/campaigns/1/tokens/stats", new TokenStats(goblinId, 10, 10, ""));
        ChatOut denied = playerErrors.poll(5, TimeUnit.SECONDS);
        assertNotNull(denied);
        assertTrue(denied.text().contains("only the GM"), denied.text());

        String nine = "a,b,c,d,e,f,g,h,i";
        gmLive.send("/app/campaigns/1/tokens/stats", new TokenStats(goblinId, 10, 10, nine));
        assertTrue(gmErrors.poll(5, TimeUnit.SECONDS).text().contains("at most 8"));

        gmLive.send("/app/campaigns/1/tokens/stats", new TokenStats(goblinId, 10, 10, "x".repeat(25)));
        assertTrue(gmErrors.poll(5, TimeUnit.SECONDS).text().contains("24 characters"));
    }
}
