package org.cheeseboard.asset;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** An uploaded (and cleaned) picture. The file is saved as <id>.webp in the assets folder. */
@Entity
@Table(name = "assets")
public class Asset {

    @Id
    private UUID id; // a long random id, so nobody can guess other pictures' addresses
    private Long campaignId;
    @Enumerated(EnumType.STRING)
    private AssetKind kind;
    private int width;
    private int height;
    private Instant createdAt;

    protected Asset() {}

    public Asset(Long campaignId, AssetKind kind, int width, int height) {
        this.id = UUID.randomUUID();
        this.campaignId = campaignId;
        this.kind = kind;
        this.width = width;
        this.height = height;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Long getCampaignId() { return campaignId; }
    public AssetKind getKind() { return kind; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
}
