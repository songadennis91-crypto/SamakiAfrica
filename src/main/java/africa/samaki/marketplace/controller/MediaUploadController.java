package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.MediaAsset;
import africa.samaki.marketplace.repository.MediaAssetRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Controller
public class MediaUploadController {

    private static final long MAX_IMAGE_BYTES = 10L * 1024L * 1024L; // 10 MB per photo
    private static final long MAX_VIDEO_BYTES = 25L * 1024L * 1024L; // 25 MB per video

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "mp4", "webm", "mov", "m4v", "3gp"
    );

    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif", "heic", "heif");
    private static final Set<String> VIDEO_EXTENSIONS = Set.of("mp4", "webm", "mov", "m4v", "3gp");

    private final Path uploadDir;
    private final MediaAssetRepository mediaAssetRepository;

    public MediaUploadController(@Value("${samaki.upload-dir:uploads}") String uploadDir,
                                 MediaAssetRepository mediaAssetRepository) throws IOException {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.mediaAssetRepository = mediaAssetRepository;
        Files.createDirectories(this.uploadDir);
    }

    @PostMapping("/media/upload")
    @ResponseBody
    public ResponseEntity<?> uploadMedia(@RequestParam("file") MultipartFile file, Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Please log in before uploading photos or videos."));
        }
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "No file selected."));
        }

        String ext = resolveExtension(file.getOriginalFilename(), file.getContentType());
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Unsupported file type. Allowed photos: JPEG, JPG, PNG, WebP, GIF, HEIC. Videos: MP4, WebM, MOV."
            ));
        }

        boolean isVideo = VIDEO_EXTENSIONS.contains(ext);
        long maxBytes = isVideo ? MAX_VIDEO_BYTES : MAX_IMAGE_BYTES;
        if (file.getSize() > maxBytes) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", isVideo
                            ? "Video file is too large (max 25 MB)."
                            : "Image file is too large (max 10 MB)."
            ));
        }

        try {
            byte[] bytes = file.getBytes();
            if (!isVideo && !isValidImageSignature(ext, bytes)) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "The selected file is not a valid image (corrupted or mismatched format)."
                ));
            }

            String safeName = UUID.randomUUID() + "." + ext;
            String resolvedContentType = resolveMimeType(ext, file.getContentType());

            MediaAsset asset = new MediaAsset();
            asset.setFileName(safeName);
            asset.setOriginalFilename(sanitizeFilename(file.getOriginalFilename(), safeName));
            asset.setContentType(resolvedContentType);
            asset.setMediaType(isVideo ? "VIDEO" : "IMAGE");
            asset.setSizeBytes(bytes.length);
            asset.setData(bytes);
            asset.setUploadedByEmail(principal.getName());
            mediaAssetRepository.save(asset);

            // Best-effort local disk cache (PostgreSQL MediaAsset remains the permanent source of truth)
            try {
                Path target = this.uploadDir.resolve(safeName).normalize();
                if (target.startsWith(this.uploadDir)) {
                    Files.write(target, bytes);
                }
            } catch (IOException ignored) {
                // Local disk might be read-only or ephemeral; database copy is intact
            }

            return ResponseEntity.ok(Map.of(
                    "id", asset.getId(),
                    "fileName", safeName,
                    "originalName", asset.getOriginalFilename(),
                    "sizeBytes", asset.getSizeBytes(),
                    "url", "/uploads/" + safeName,
                    "mediaType", asset.getMediaType(),
                    "storage", "persistent-db"
            ));
        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Could not read uploaded file. Please try again."));
        }
    }

    @PostMapping("/media/delete")
    @ResponseBody
    public ResponseEntity<?> deleteMedia(@RequestParam String url, Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        String fileName = extractFileNameFromUrl(url);
        if (fileName == null) {
            return ResponseEntity.ok(Map.of("deleted", false));
        }
        Optional<MediaAsset> opt = mediaAssetRepository.findByFileName(fileName);
        if (opt.isPresent()) {
            MediaAsset asset = opt.get();
            if (asset.getUploadedByEmail() == null || asset.getUploadedByEmail().equalsIgnoreCase(principal.getName())) {
                mediaAssetRepository.delete(asset);
                try {
                    Path local = this.uploadDir.resolve(fileName).normalize();
                    if (local.startsWith(this.uploadDir)) {
                        Files.deleteIfExists(local);
                    }
                } catch (IOException ignored) {}
                return ResponseEntity.ok(Map.of("deleted", true));
            }
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "You cannot remove this file."));
        }
        return ResponseEntity.ok(Map.of("deleted", false));
    }

    @GetMapping({"/uploads/{filename:.+}", "/media/file/{filename:.+}"})
    @ResponseBody
    public ResponseEntity<byte[]> serveFile(@PathVariable String filename) {
        if (filename == null || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            return ResponseEntity.badRequest().build();
        }

        // Primary permanent source: PostgreSQL MediaAsset (survives Render restarts/redeploys)
        Optional<MediaAsset> assetOpt = mediaAssetRepository.findByFileName(filename);
        if (assetOpt.isPresent()) {
            MediaAsset asset = assetOpt.get();
            MediaType mediaType = safeParseMediaType(asset.getContentType(), filename);
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
                    .eTag("\"" + asset.getFileName() + "\"")
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + sanitizeFilename(asset.getOriginalFilename(), filename) + "\"")
                    .contentType(mediaType)
                    .contentLength(asset.getData().length)
                    .body(asset.getData());
        }

        // Legacy disk fallback if pre-migration local files still exist on disk
        try {
            Path file = this.uploadDir.resolve(filename).normalize();
            if (file.startsWith(this.uploadDir) && Files.exists(file) && Files.isRegularFile(file)) {
                byte[] bytes = Files.readAllBytes(file);
                MediaType mediaType = safeParseMediaType(Files.probeContentType(file), filename);
                return ResponseEntity.ok()
                        .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                        .contentType(mediaType)
                        .contentLength(bytes.length)
                        .body(bytes);
            }
        } catch (IOException ignored) {
        }

        return ResponseEntity.notFound().build();
    }

    public static String extractFileNameFromUrl(String url) {
        if (url == null || url.isBlank()) return null;
        String clean = url.trim();
        if (clean.startsWith("/uploads/")) {
            clean = clean.substring("/uploads/".length());
        } else if (clean.startsWith("/media/file/")) {
            clean = clean.substring("/media/file/".length());
        } else {
            return null;
        }
        int qIdx = clean.indexOf('?');
        if (qIdx >= 0) clean = clean.substring(0, qIdx);
        if (clean.contains("..") || clean.contains("/") || clean.contains("\\") || clean.isBlank()) {
            return null;
        }
        return clean;
    }

    private boolean isValidImageSignature(String ext, byte[] bytes) {
        if (bytes == null || bytes.length < 4) return false;
        return switch (ext) {
            case "jpg", "jpeg" -> (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
            case "png" -> (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47;
            case "gif" -> bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8';
            case "webp" -> bytes.length >= 12
                    && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            case "heic", "heif" -> bytes.length >= 12 && bytes[4] == 'f' && bytes[5] == 't' && bytes[6] == 'y' && bytes[7] == 'p';
            default -> false;
        };
    }

    private String resolveExtension(String originalFilename, String contentType) {
        if (originalFilename != null && originalFilename.contains(".")) {
            String ext = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase();
            if (ALLOWED_EXTENSIONS.contains(ext)) {
                return ext;
            }
        }
        if (contentType == null) return "";
        String base = contentType.split(";")[0].trim().toLowerCase();
        return switch (base) {
            case "image/jpeg", "image/jpg", "image/pjpeg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            case "image/gif" -> "gif";
            case "image/heic" -> "heic";
            case "image/heif" -> "heif";
            case "video/mp4" -> "mp4";
            case "video/webm" -> "webm";
            case "video/quicktime" -> "mov";
            case "video/x-m4v" -> "m4v";
            case "video/3gpp" -> "3gp";
            default -> "";
        };
    }

    private String resolveMimeType(String ext, String provided) {
        if (provided != null && !provided.isBlank() && !provided.equalsIgnoreCase("application/octet-stream")) {
            return provided.split(";")[0].trim();
        }
        return switch (ext) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            case "gif" -> "image/gif";
            case "heic" -> "image/heic";
            case "heif" -> "image/heif";
            case "mp4" -> "video/mp4";
            case "webm" -> "video/webm";
            case "mov" -> "video/quicktime";
            case "m4v" -> "video/x-m4v";
            case "3gp" -> "video/3gpp";
            default -> MediaType.APPLICATION_OCTET_STREAM_VALUE;
        };
    }

    private MediaType safeParseMediaType(String contentType, String filename) {
        try {
            if (contentType != null && !contentType.isBlank()) {
                return MediaType.parseMediaType(contentType);
            }
        } catch (Exception ignored) {}
        String ext = filename.contains(".") ? filename.substring(filename.lastIndexOf('.') + 1).toLowerCase() : "";
        return MediaType.parseMediaType(resolveMimeType(ext, null));
    }

    private String sanitizeFilename(String original, String fallback) {
        if (original == null || original.isBlank()) return fallback;
        return original.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
