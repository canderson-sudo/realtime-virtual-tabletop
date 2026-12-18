package org.cheeseboard.table;

import java.security.Principal;
import java.util.List;

import org.cheeseboard.account.CurrentUser;
import org.cheeseboard.account.User;
import org.cheeseboard.campaign.CampaignAccess;
import org.cheeseboard.campaign.Role;
import org.cheeseboard.dice.DiceRoller;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;

/** Chat and dice for one campaign. "/r 2d6" or "/roll 2d6" rolls instead of chatting. */
@Controller
public class ChatController {

    private final DiceRoller dice;
    private final ChatMessageRepository messages;
    private final CampaignAccess access;
    private final CurrentUser currentUser;

    public ChatController(DiceRoller dice, ChatMessageRepository messages, CampaignAccess access,
            CurrentUser currentUser) {
        this.dice = dice;
        this.messages = messages;
        this.access = access;
        this.currentUser = currentUser;
    }

    // Browsers send to /app/campaigns/5/chat; the answer goes to everyone on /topic/campaigns/5/chat
    @MessageMapping("/campaigns/{id}/chat")
    @SendTo("/topic/campaigns/{id}/chat")
    public ChatOut chat(@DestinationVariable Long id, ChatIn in, Principal principal) {
        User me = currentUser.of(principal);
        if (access.roleIn(id, me) == Role.SPECTATOR) {
            throw new IllegalArgumentException("spectators can't chat");
        }
        String text = in.text() == null ? "" : in.text().strip();
        if (text.isEmpty() || text.length() > 500) {
            throw new IllegalArgumentException("messages must be 1-500 characters");
        }

        String lower = text.toLowerCase();
        ChatMessage message;
        if (lower.startsWith("/r ") || lower.startsWith("/roll ")) {
            String expression = text.substring(text.indexOf(' ') + 1);
            message = ChatMessage.roll(id, me.getDisplayName(), dice.roll(expression));
        } else {
            message = ChatMessage.chat(id, me.getDisplayName(), text);
        }
        return messages.save(message).toOut();
    }

    /** The last 100 messages, oldest first, for when you open the campaign. */
    @GetMapping("/api/campaigns/{id}/messages")
    @ResponseBody
    public List<ChatOut> history(@PathVariable Long id, Principal principal) {
        access.roleIn(id, currentUser.of(principal));
        return messages.findTop100ByCampaignIdOrderByIdDesc(id).reversed().stream()
                .map(ChatMessage::toOut)
                .toList();
    }
}
