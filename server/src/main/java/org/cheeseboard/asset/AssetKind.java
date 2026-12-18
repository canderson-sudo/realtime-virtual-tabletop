package org.cheeseboard.asset;

/** What a picture is for. Each kind has its own maximum size. */
public enum AssetKind {
    MAP(4096),   // 4096 px is the biggest picture every phone's graphics chip can handle
    TOKEN(512);

    public final int maxSide;

    AssetKind(int maxSide) {
        this.maxSide = maxSide;
    }
}
