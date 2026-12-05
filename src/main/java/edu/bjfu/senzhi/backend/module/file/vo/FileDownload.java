package edu.bjfu.senzhi.backend.module.file.vo;

import java.nio.file.Path;

/**
 * 受控下载结果：仅在校验通过后由 Service 返回。
 */
public class FileDownload {

    private final Path path;
    private final String contentType;
    private final String originalName;
    private final long contentLength;

    public FileDownload(Path path, String contentType, String originalName, long contentLength) {
        this.path = path;
        this.contentType = contentType;
        this.originalName = originalName;
        this.contentLength = contentLength;
    }

    public Path getPath() {
        return path;
    }

    public String getContentType() {
        return contentType;
    }

    public String getOriginalName() {
        return originalName;
    }

    public long getContentLength() {
        return contentLength;
    }
}
