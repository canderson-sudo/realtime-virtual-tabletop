package org.cheeseboard.table;

import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/**
 * When any live-message handler (chat, tokens, ...) throws, only the sender hears about it,
 * on /user/queue/errors. broadcast = false: only the browser tab that sent it.
 */
@ControllerAdvice
public class MessageErrors {

    @MessageExceptionHandler
    @SendToUser(destinations = "/queue/errors", broadcast = false)
    public ChatOut problem(Exception e) {
        String reason = switch (e) {
            case IllegalArgumentException bad -> bad.getMessage();
            case ResponseStatusException status -> status.getReason() != null ? status.getReason() : "not allowed";
            default -> "something went wrong";
        };
        return ChatOut.system("Not done: " + reason);
    }
}
