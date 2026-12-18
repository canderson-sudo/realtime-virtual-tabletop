package org.cheeseboard.asset;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Principal;
import java.time.Duration;
import java.util.UUID;

import org.cheeseboard.account.CurrentUser;
import org.cheeseboard.account.User;
import org.cheeseboard.campaign.CampaignAccess;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AssetController {

    public record AssetView(UUID id, AssetKind kind, int width, int height) {}

    private final AssetRepository assets;
    private final WorkerClient worker;
    private final CampaignAccess access;
    private final CurrentUser currentUser;
    private final Path folder;

    public AssetController(AssetRepository assets, WorkerClient worker, CampaignAccess access,
            CurrentUser currentUser, @Value("${cheeseboard.assets-dir}") String assetsDir) throws IOException {
        this.assets = assets;
        this.worker = worker;
        this.access = access;
        this.currentUser = currentUser;
        this.folder = Path.of(assetsDir);
        Files.createDirectories(folder); // make the folder on first start
    }

    /** GM uploads a map or token picture. */
    @PostMapping("/api/campaigns/{id}/assets")
    public AssetView upload(@PathVariable Long id, @RequestParam AssetKind kind,
            @RequestParam MultipartFile file, Principal principal) throws IOException {
        access.requireGm(id, currentUser.of(principal));
        WorkerClient.CleanImage clean = worker.cleanImage(file.getBytes(), kind.maxSide);
        Asset asset = new Asset(id, kind, clean.width(), clean.height());
        Files.write(fileOf(asset.getId()), clean.webp());
        assets.save(asset);
        return new AssetView(asset.getId(), kind, asset.getWidth(), asset.getHeight());
    }

    /** Anyone in the campaign may download its pictures. */
    @GetMapping("/api/assets/{assetId}")
    public ResponseEntity<Resource> download(@PathVariable UUID assetId, Principal principal) {
        User me = currentUser.of(principal);
        Asset asset = assets.findById(assetId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        access.roleIn(asset.getCampaignId(), me);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("image/webp"))
                // a picture never changes once uploaded, so the browser may keep it (privately) for a year
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable())
                .body(new FileSystemResource(fileOf(assetId)));
    }

    private Path fileOf(UUID assetId) {
        // UUID.toString() is only hex digits and dashes, so this can't escape the folder
        return folder.resolve(assetId + ".webp");
    }
}
