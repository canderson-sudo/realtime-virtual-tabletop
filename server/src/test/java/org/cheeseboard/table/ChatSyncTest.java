package org.cheeseboard.table;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

import org.cheeseboard.support.Browser;
import org.cheeseboard.support.DatabaseTest;
import org.cheeseboard.support.Live;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/** Starts the real server and checks who hears what over the live connection. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ChatSyncTest extends DatabaseTest {

    @LocalServerPort
    int port;

    private final List<Live> connections = new ArrayList<>();

    @AfterEach
    void hangUp() {
        connections.forEach(Live::close); // don't leave connections behind for the next test
    }

    private Live connect(Browser browser) throws Exception {
        Live live = Live.connect(port, browser);
        connections.add(live);
        return live;
    }

    private static String inviteCode(Browser gm, int campaignId) {
        return gm.get("/api/campaigns/" + campaignId).body().replaceAll(".*\"inviteCode\":\"([^\"]+)\".*", "$1");
    }

    @Test
    void rollIsSentToEveryoneInTheCampaign() throws Exception {
        Browser gm = new Browser(port).signUp("gm", null);
        gm.postJson("/api/campaigns", "{\"name\":\"Test\"}");
        Browser player = new Browser(port).signUp("player", inviteCode(gm, 1));

        Live gmLive = connect(gm);
        BlockingQueue<ChatOut> gmInbox = gmLive.listen("/topic/campaigns/1/chat", ChatOut.class);
        BlockingQueue<ChatOut> playerInbox = connect(player).listen("/topic/campaigns/1/chat", ChatOut.class);

        gmLive.send("/app/campaigns/1/chat", new ChatIn("/r 2d6+1"));

        for (BlockingQueue<ChatOut> inbox : List.of(gmInbox, playerInbox)) {
            ChatOut got = inbox.poll(5, TimeUnit.SECONDS);
            assertNotNull(got, "message never arrived");
            assertEquals("roll", got.kind());
            assertEquals("gm", got.name()); // the name comes from the login, not from the message
        }
        // and it was saved for later
        assertTrue(player.get("/api/campaigns/1/messages").body().contains("2d6+1"));
    }

    @Test
    void badRollIsOnlyReportedToTheSender() throws Exception {
        Browser gm = new Browser(port).signUp("gm", null);
        gm.postJson("/api/campaigns", "{\"name\":\"Test\"}");
        Live live = connect(gm);
        BlockingQueue<ChatOut> errors = live.listen("/user/queue/errors", ChatOut.class);

        live.send("/app/campaigns/1/chat", new ChatIn("/r banana"));

        ChatOut got = errors.poll(5, TimeUnit.SECONDS);
        assertNotNull(got);
        assertTrue(got.text().contains("can't read"));
    }

    @Test
    void outsidersCannotListenIn() throws Exception {
        Browser gm = new Browser(port).signUp("gm", null);
        gm.postJson("/api/campaigns", "{\"name\":\"Mine\"}");
        gm.postJson("/api/campaigns", "{\"name\":\"Other\"}");
        Browser outsider = new Browser(port).signUp("outsider", inviteCode(gm, 2)); // only in campaign 2

        BlockingQueue<ChatOut> outsiderInbox = connect(outsider).listen("/topic/campaigns/1/chat", ChatOut.class);
        Live gmLive = connect(gm);
        BlockingQueue<ChatOut> gmInbox = gmLive.listen("/topic/campaigns/1/chat", ChatOut.class);

        gmLive.send("/app/campaigns/1/chat", new ChatIn("secret plans"));

        assertNotNull(gmInbox.poll(5, TimeUnit.SECONDS), "the GM should get it");
        assertNull(outsiderInbox.poll(1, TimeUnit.SECONDS), "the outsider must not");
    }

    @Test
    void notLoggedInCannotConnect() {
        assertThrows(Exception.class, () -> connect(new Browser(port)));
    }
}
