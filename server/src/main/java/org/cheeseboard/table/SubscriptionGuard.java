package org.cheeseboard.table;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.cheeseboard.account.CurrentUser;
import org.cheeseboard.campaign.CampaignAccess;
import org.cheeseboard.campaign.Role;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Checks every "subscribe" request. Without this, anyone logged in could listen
 * to /topic/campaigns/5/chat even if they aren't in campaign 5.
 */
@Component
public class SubscriptionGuard implements ChannelInterceptor {

    // e.g. /topic/campaigns/5/chat  ->  group 1 = "5", group 2 = "chat"
    private static final Pattern CAMPAIGN_TOPIC = Pattern.compile("/topic/campaigns/(\\d+)/([a-z-]+)");

    private final CampaignAccess access;
    private final CurrentUser currentUser;

    public SubscriptionGuard(CampaignAccess access, CurrentUser currentUser) {
        this.access = access;
        this.currentUser = currentUser;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor stomp = StompHeaderAccessor.wrap(message);
        if (stomp.getCommand() != StompCommand.SUBSCRIBE) {
            return message; // only subscriptions are checked here
        }
        String destination = stomp.getDestination() == null ? "" : stomp.getDestination();
        if (destination.startsWith("/user/")) {
            return message; // your own private queue is always fine
        }
        Matcher m = CAMPAIGN_TOPIC.matcher(destination);
        if (!m.matches()) {
            throw new AccessDeniedException("unknown destination " + destination);
        }
        Role role;
        try {
            role = access.roleIn(Long.parseLong(m.group(1)), currentUser.of(stomp.getUser()));
        } catch (RuntimeException e) {
            throw new AccessDeniedException("not a member of that campaign");
        }
        // topics starting with "gm-" carry secrets: GM only
        if (m.group(2).startsWith("gm-") && role != Role.GM) {
            throw new AccessDeniedException("GM only");
        }
        return message;
    }
}
