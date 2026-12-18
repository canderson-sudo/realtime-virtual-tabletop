package org.cheeseboard.table;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * Turns on live connections.
 *   Browsers connect to   /ws
 *   They send to          /app/...    (handled by our @MessageMapping methods)
 *   They listen on        /topic/...  (everyone subscribed gets each message)
 *                   and   /user/queue/... (private messages just for them)
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    // Web addresses allowed to open a live connection (set in application.properties)
    @Value("${cheeseboard.allowed-origins}")
    private String[] allowedOrigins;

    private final SubscriptionGuard subscriptionGuard;

    public WebSocketConfig(SubscriptionGuard subscriptionGuard) {
        this.subscriptionGuard = subscriptionGuard;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOrigins(allowedOrigins);
        registry.setPreserveReceiveOrder(true); // handle each player's messages in the order sent
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setPreservePublishOrder(true); // deliver to each player in the order we sent
        registry.setApplicationDestinationPrefixes("/app");
    }

    // Every message coming in from a browser passes the guard first
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(subscriptionGuard);
    }
}
