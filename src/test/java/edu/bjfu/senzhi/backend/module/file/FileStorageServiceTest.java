package edu.bjfu.senzhi.backend.module.file;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.module.file.service.FileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    private FileStorageService storage;

    @BeforeEach
    void setUp() {
        storage = new FileStorageService(tempDir.toString());
    }

    @Test
    void rejectsExecutableAndPageExtensions() {
        byte[] content = {1, 2, 3};
        assertThrows(BizException.class, () -> storage.store(
                new MockMultipartFile("file", "shell.jsp", "text/plain", content)));
        assertThrows(BizException.class, () -> storage.store(
                new MockMultipartFile("file", "virus.exe", "application/octet-stream", content)));
        assertThrows(BizException.class, () -> storage.store(
                new MockMultipartFile("file", "no-extension", "image/png", content)));
    }

    @Test
    void storesImageWithUuidNameAndDigest() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "Photo.PNG", "image/png", new byte[]{1, 2, 3, 4});

        FileStorageService.StoredFile stored = storage.store(file);

        assertTrue(stored.getStoredName().matches("^[0-9a-f]{32}\\.png$"),
                "服务端文件名必须是 UUID + 小写扩展名，实际: " + stored.getStoredName());
        assertEquals("IMAGE", stored.getMediaCategory());
        assertEquals("image/png", stored.getMimeType());
        assertEquals(4L, stored.getFileSize());
        assertTrue(stored.getSha256Hash().matches("^[0-9a-f]{64}$"));

        Path saved = storage.resolve(stored.getStoragePath());
        assertTrue(Files.exists(saved), "文件必须已落盘");
        assertTrue(saved.normalize().startsWith(tempDir.toAbsolutePath().normalize()),
                "落盘路径不得逃逸出存储根目录");
    }

    @Test
    void defaultsMimeWhenClientSendsNone() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "shot.png", null, new byte[]{9});

        FileStorageService.StoredFile stored = storage.store(file);

        assertEquals("image/*", stored.getMimeType());
    }

    @Test
    void rejectsOversizedFile() {
        byte[] tooBig = new byte[(int) FileStorageService.MAX_FILE_SIZE + 1];
        assertThrows(BizException.class, () -> storage.store(
                new MockMultipartFile("file", "big.png", "image/png", tooBig)));
    }

    @Test
    void rejectsMimeThatContradictsExtension() {
        assertThrows(BizException.class, () -> storage.store(
                new MockMultipartFile("file", "fake.png", "text/html", new byte[]{1})));
        assertThrows(BizException.class, () -> storage.store(
                new MockMultipartFile("file", "fake.wav", "application/x-msdownload", new byte[]{1})));
        assertThrows(BizException.class, () -> storage.store(
                new MockMultipartFile("file", "fake.png", "audio/mpeg", new byte[]{1})));
    }

    @Test
    void rejectsSvgMimeOnImageExtension() {
        assertThrows(BizException.class, () -> storage.store(
                new MockMultipartFile("file", "xss.png", "image/svg+xml", new byte[]{1})),
                "SVG 可携带脚本，内联预览会形成存储型 XSS");
        assertThrows(BizException.class, () -> storage.store(
                new MockMultipartFile("file", "xss.jpg", "image/svg+xml;charset=utf-8", new byte[]{1})));
    }

    @Test
    void rejectsEmptyFile() {
        assertThrows(BizException.class, () -> storage.store(
                new MockMultipartFile("file", "empty.png", "image/png", new byte[0])));
    }

    @Test
    void resolveBlocksPathTraversal() {
        assertThrows(BizException.class, () -> storage.resolve("../escape.txt"));
        assertThrows(BizException.class, () -> storage.resolve("a/../../escape.txt"));
        assertThrows(BizException.class, () -> storage.resolve(""));
    }
}
