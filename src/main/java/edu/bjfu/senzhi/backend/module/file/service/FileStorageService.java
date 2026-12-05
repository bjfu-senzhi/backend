package edu.bjfu.senzhi.backend.module.file.service;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.file.enums.MediaCategory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 本地磁盘文件存储。
 *
 * <p>安全要点：扩展名白名单、MIME 与介质类型一致性校验、UUID 重命名（不使用原始文件名）、
 * 路径穿越防护、单文件大小上限。</p>
 */
@Component
public class FileStorageService {

    public static final long MAX_FILE_SIZE = 20L * 1024 * 1024;

    private static final DateTimeFormatter DIRECTORY_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM");
    private static final Map<String, MediaCategory> EXT_CATEGORIES;

    static {
        Map<String, MediaCategory> map = new LinkedHashMap<>();
        for (String ext : new String[]{"jpg", "jpeg", "png", "gif", "webp"}) {
            map.put(ext, MediaCategory.IMAGE);
        }
        for (String ext : new String[]{"wav", "mp3"}) {
            map.put(ext, MediaCategory.AUDIO);
        }
        for (String ext : new String[]{"pdf", "doc", "docx", "xls", "xlsx"}) {
            map.put(ext, MediaCategory.DOC);
        }
        EXT_CATEGORIES = Collections.unmodifiableMap(map);
    }

    private final Path root;

    public FileStorageService(@Value("${file.storage.root:./uploads}") String rootDir) {
        this.root = Paths.get(rootDir).toAbsolutePath().normalize();
    }

    /**
     * 校验并落盘，返回服务端重命名信息。
     */
    public StoredFile store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "上传文件不能为空");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BizException(ErrorCode.BAD_REQUEST, "文件大小不能超过 20MB");
        }

        String ext = resolveExtension(file.getOriginalFilename());
        MediaCategory category = EXT_CATEGORIES.get(ext);
        if (category == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不支持的文件类型: ." + ext);
        }

        String mimeType = normalizeMime(file.getContentType(), category);
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String relativeDirectory = LocalDate.now().format(DIRECTORY_FORMAT);
        String storagePath = relativeDirectory + "/" + storedName;

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new BizException(ErrorCode.INTERNAL_ERROR, "读取上传文件失败");
        }

        Path target = resolve(storagePath);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content);
        } catch (IOException e) {
            throw new BizException(ErrorCode.INTERNAL_ERROR, "保存上传文件失败");
        }

        return new StoredFile(storedName, storagePath, ext, mimeType, category.getCode(),
                (long) content.length, sha256(content));
    }

    /**
     * 将相对存储路径解析为绝对路径，并阻止路径穿越。
     */
    public Path resolve(String storagePath) {
        if (storagePath == null || storagePath.trim().isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "文件路径不能为空");
        }
        Path resolved = root.resolve(storagePath).normalize();
        if (!resolved.startsWith(root)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "非法的文件路径");
        }
        return resolved;
    }

    /**
     * 删除磁盘文件；失败仅记录而不抛出，避免影响主流程。
     */
    public void deleteQuietly(String storagePath) {
        try {
            Files.deleteIfExists(resolve(storagePath));
        } catch (Exception ignored) {
            // 清理失败交由运维处理，事务回滚不应因磁盘清理而失败
        }
    }

    public Path getRoot() {
        return root;
    }

    private static String resolveExtension(String originalFilename) {
        if (originalFilename == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "文件名不能为空");
        }
        String name = Paths.get(originalFilename).getFileName().toString();
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            throw new BizException(ErrorCode.BAD_REQUEST, "文件缺少扩展名");
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String normalizeMime(String rawMime, MediaCategory category) {
        String mime = rawMime == null ? null : rawMime.trim().toLowerCase(Locale.ROOT);
        if (mime == null || mime.isEmpty() || "application/octet-stream".equals(mime)) {
            return defaultMime(category);
        }
        // 显式拦截 SVG：其可携带脚本，内联预览时等同存储型 XSS
        if (mime.startsWith("text/") || mime.contains("html") || mime.contains("svg")
                || mime.contains("javascript") || mime.contains("x-msdownload")) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不允许上传可执行或网页类文件");
        }
        switch (category) {
            case IMAGE:
                if (!mime.startsWith("image/")) {
                    throw new BizException(ErrorCode.BAD_REQUEST, "文件内容与图片类型不匹配");
                }
                break;
            case AUDIO:
                if (!mime.startsWith("audio/")) {
                    throw new BizException(ErrorCode.BAD_REQUEST, "文件内容与音频类型不匹配");
                }
                break;
            case DOC:
                if (!mime.startsWith("application/")) {
                    throw new BizException(ErrorCode.BAD_REQUEST, "文件内容与文档类型不匹配");
                }
                break;
            default:
                break;
        }
        return mime;
    }

    private static String defaultMime(MediaCategory category) {
        switch (category) {
            case IMAGE:
                return "image/*";
            case AUDIO:
                return "audio/*";
            case DOC:
                return "application/octet-stream";
            default:
                return "application/octet-stream";
        }
    }

    private static String sha256(byte[] content) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content);
            StringBuilder builder = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    public static Set<String> allowedExtensions() {
        return EXT_CATEGORIES.keySet();
    }

    /**
     * 落盘结果。
     */
    public static final class StoredFile {

        private final String storedName;
        private final String storagePath;
        private final String fileExt;
        private final String mimeType;
        private final String mediaCategory;
        private final Long fileSize;
        private final String sha256Hash;

        StoredFile(String storedName, String storagePath, String fileExt, String mimeType,
                   String mediaCategory, Long fileSize, String sha256Hash) {
            this.storedName = storedName;
            this.storagePath = storagePath;
            this.fileExt = fileExt;
            this.mimeType = mimeType;
            this.mediaCategory = mediaCategory;
            this.fileSize = fileSize;
            this.sha256Hash = sha256Hash;
        }

        public String getStoredName() {
            return storedName;
        }

        public String getStoragePath() {
            return storagePath;
        }

        public String getFileExt() {
            return fileExt;
        }

        public String getMimeType() {
            return mimeType;
        }

        public String getMediaCategory() {
            return mediaCategory;
        }

        public Long getFileSize() {
            return fileSize;
        }

        public String getSha256Hash() {
            return sha256Hash;
        }
    }
}
