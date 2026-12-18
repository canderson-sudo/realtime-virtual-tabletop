package org.cheeseboard.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.cheeseboard.support.Browser;
import org.cheeseboard.support.DatabaseTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AccountFlowTest extends DatabaseTest {

    @LocalServerPort
    int port;

    @Autowired
    LoginAttempts loginAttempts;

    @AfterEach
    void unblock() {
        loginAttempts.forgetAll(); // don't leave localhost blocked for the next test
    }

    /** Pulls "inviteCode":"abc" out of a JSON answer. */
    private static String inviteCodeIn(String json) {
        return json.replaceAll(".*\"inviteCode\":\"([^\"]+)\".*", "$1");
    }

    @Test
    void firstUserNeedsNoInviteButSecondDoes() {
        assertEquals(204, new Browser(port).get("/api/me").statusCode()); // nobody logged in yet
        Browser gm = new Browser(port).signUp("gm", null);
        assertEquals(200, gm.get("/api/me").statusCode());

        Browser stranger = new Browser(port);
        var answer = stranger.postJson("/api/auth/register",
                "{\"username\":\"stranger\",\"password\":\"0123456789\",\"displayName\":\"S\"}");
        assertEquals(403, answer.statusCode());
    }

    @Test
    void inviteLinkLetsAPlayerJoin() {
        Browser gm = new Browser(port).signUp("gm", null);
        String created = gm.postJson("/api/campaigns", "{\"name\":\"Curse of Strahd\"}").body();
        assertTrue(created.contains("\"role\":\"GM\""));
        String code = inviteCodeIn(gm.get("/api/campaigns/1").body());

        Browser player = new Browser(port).signUp("player", code);
        String detail = player.get("/api/campaigns/1").body();
        assertTrue(detail.contains("\"role\":\"PLAYER\""));
        assertTrue(detail.contains("\"inviteCode\":null"), "players must not see the invite code");
    }

    @Test
    void outsidersCannotSeeACampaign() {
        Browser gm = new Browser(port).signUp("gm", null);
        gm.postJson("/api/campaigns", "{\"name\":\"Secret\"}");
        gm.postJson("/api/campaigns", "{\"name\":\"Other\"}");
        String otherCode = inviteCodeIn(gm.get("/api/campaigns/2").body());

        Browser player = new Browser(port).signUp("player", otherCode);
        assertEquals(404, player.get("/api/campaigns/1").statusCode());
        assertEquals(404, player.get("/api/campaigns/1/messages").statusCode());
        assertEquals(401, new Browser(port).get("/api/campaigns").statusCode());
    }

    @Test
    void tooManyWrongPasswordsGetBlocked() {
        new Browser(port).signUp("gm", null);
        Browser guesser = new Browser(port);
        for (int i = 0; i < 10; i++) {
            assertEquals(401, guesser.login("gm", "wrong-password").statusCode());
        }
        assertEquals(429, guesser.login("gm", "wrong-password").statusCode());
        // even the right password is refused while blocked
        assertEquals(429, guesser.login("gm", "correct horse battery").statusCode());
    }
}
