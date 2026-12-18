package org.cheeseboard.support;

import java.lang.reflect.Type;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

/** A live (WebSocket + STOMP) connection for tests, logged in as a Browser's user. */
public class Live implements AutoCloseable {

    private final StompSession session;

    private Live(StompSession session) {
        this.session = session;
    }

    public static Live connect(int port, Browser browser) throws Exception {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new JacksonJsonMessageConverter());
        WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
        headers.setOrigin("http://localhost:5173");
        headers.add("Cookie", browser.cookieHeader());
        StompSession session = client
                .connectAsync("ws://localhost:" + port + "/ws", headers, new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);
        return new Live(session);
    }

    /** Subscribes and returns a queue that fills up with whatever arrives. */
    public <T> BlockingQueue<T> listen(String destination, Class<T> type) throws InterruptedException {
        BlockingQueue<T> inbox = new LinkedBlockingQueue<>();
        session.subscribe(destination, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return type;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                inbox.add(type.cast(payload));
            }
        });
        Thread.sleep(200); // give the subscription a moment to register
        return inbox;
    }

    public void send(String destination, Object payload) {
        session.send(destination, payload);
    }

    @Override
    public void close() {
        if (session.isConnected()) session.disconnect();
    }
}
