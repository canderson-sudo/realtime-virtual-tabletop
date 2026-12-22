package org.cheeseboard.scene;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A playing piece on the map. x/y is its centre, in map pixels. */
@Entity
@Table(name = "tokens")
public class Token {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long sceneId;
    private String name;
    private double x;
    private double y;
    private int size;
    private String color;
    private UUID imageAssetId;
    private Long ownerUserId;
    @Enumerated(EnumType.STRING)
    private Layer layer;
    private int hpMax;
    private int hpCurrent;
    private String conditions = "";
    private Instant createdAt;

    protected Token() {}

    public Token(Long sceneId, double x, double y) {
        this.sceneId = sceneId;
        this.x = x;
        this.y = y;
        this.createdAt = Instant.now();
    }

    public void moveTo(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /** Everything the GM can change in the token's settings. */
    public void setDetails(String name, int size, String color, UUID imageAssetId, Long ownerUserId, Layer layer) {
        this.name = name;
        this.size = size;
        this.color = color;
        this.imageAssetId = imageAssetId;
        this.ownerUserId = ownerUserId;
        this.layer = layer;
    }

    /** Hit points and conditions. Current HP is kept between 0 and max. */
    public void setStats(int hpMax, int hpCurrent, String conditions) {
        this.hpMax = Math.max(0, hpMax);
        this.hpCurrent = Math.max(0, Math.min(this.hpMax, hpCurrent));
        this.conditions = conditions;
    }

    public Long getId() { return id; }
    public Long getSceneId() { return sceneId; }
    public String getName() { return name; }
    public double getX() { return x; }
    public double getY() { return y; }
    public int getSize() { return size; }
    public String getColor() { return color; }
    public UUID getImageAssetId() { return imageAssetId; }
    public Long getOwnerUserId() { return ownerUserId; }
    public Layer getLayer() { return layer; }
    public int getHpMax() { return hpMax; }
    public int getHpCurrent() { return hpCurrent; }
    public String getConditions() { return conditions; }
}
