package org.cheeseboard.table;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.cheeseboard.dice.DiceResult;

/** One saved chat line or roll, so people who join later can scroll back. */
@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long campaignId;
    private String authorName;
    private String kind;
    private String text;
    private String rollExpression;
    private Integer rollTotal;
    private String rollBreakdown;
    private Instant createdAt;

    protected ChatMessage() {}

    public static ChatMessage chat(Long campaignId, String authorName, String text) {
        ChatMessage m = new ChatMessage();
        m.campaignId = campaignId;
        m.authorName = authorName;
        m.kind = "chat";
        m.text = text;
        m.createdAt = Instant.now();
        return m;
    }

    public static ChatMessage roll(Long campaignId, String authorName, DiceResult roll) {
        ChatMessage m = new ChatMessage();
        m.campaignId = campaignId;
        m.authorName = authorName;
        m.kind = "roll";
        m.rollExpression = roll.expression();
        m.rollTotal = roll.total();
        m.rollBreakdown = roll.breakdown();
        m.createdAt = Instant.now();
        return m;
    }

    /** Converts the saved row into what the browser expects. */
    public ChatOut toOut() {
        DiceResult roll = kind.equals("roll") ? new DiceResult(rollExpression, rollTotal, rollBreakdown) : null;
        return new ChatOut(id, kind, authorName, text, roll, createdAt);
    }
}
