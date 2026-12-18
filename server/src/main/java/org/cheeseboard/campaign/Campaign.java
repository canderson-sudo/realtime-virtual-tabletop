package org.cheeseboard.campaign;

import java.security.SecureRandom;
import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "campaigns")
public class Campaign {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String LETTERS = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String inviteCode;
    private Instant createdAt;

    protected Campaign() {}

    public Campaign(String name) {
        this.name = name;
        this.inviteCode = newInviteCode();
        this.createdAt = Instant.now();
    }

    /** Makes the old invite link stop working. */
    public void resetInviteCode() {
        this.inviteCode = newInviteCode();
    }

    // 16 random letters/digits (look-alikes like l/1/O/0 left out): impossible to guess
    private static String newInviteCode() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            code.append(LETTERS.charAt(RANDOM.nextInt(LETTERS.length())));
        }
        return code.toString();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getInviteCode() { return inviteCode; }
}
