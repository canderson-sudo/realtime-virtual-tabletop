package org.cheeseboard.campaign;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** "User X is in campaign Y as role Z". */
@Entity
@Table(name = "memberships")
public class Membership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long campaignId;
    private Long userId;
    @Enumerated(EnumType.STRING) // store "GM", not a number
    private Role role;

    protected Membership() {}

    public Membership(Long campaignId, Long userId, Role role) {
        this.campaignId = campaignId;
        this.userId = userId;
        this.role = role;
    }

    public Long getCampaignId() { return campaignId; }
    public Long getUserId() { return userId; }
    public Role getRole() { return role; }
}
