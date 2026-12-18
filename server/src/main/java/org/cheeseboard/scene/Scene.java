package org.cheeseboard.scene;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "scenes")
public class Scene {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long campaignId;
    private String name;
    private UUID mapAssetId;
    private int width = 1400;
    private int height = 1000;
    private int gridSize = 70;
    // Spring would guess "grid_offsetx" for these names, so spell the columns out
    @Column(name = "grid_offset_x")
    private int gridOffsetX;
    @Column(name = "grid_offset_y")
    private int gridOffsetY;
    private Instant createdAt;

    protected Scene() {}

    public Scene(Long campaignId, String name) {
        this.campaignId = campaignId;
        this.name = name;
        this.createdAt = Instant.now();
    }

    public void setMap(UUID assetId, int width, int height) {
        this.mapAssetId = assetId;
        this.width = width;
        this.height = height;
    }

    public void setGrid(int size, int offsetX, int offsetY) {
        this.gridSize = size;
        this.gridOffsetX = offsetX;
        this.gridOffsetY = offsetY;
    }

    public Long getId() { return id; }
    public Long getCampaignId() { return campaignId; }
    public String getName() { return name; }
    public UUID getMapAssetId() { return mapAssetId; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public int getGridSize() { return gridSize; }
    public int getGridOffsetX() { return gridOffsetX; }
    public int getGridOffsetY() { return gridOffsetY; }
}
