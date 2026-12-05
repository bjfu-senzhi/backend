package edu.bjfu.senzhi.backend.module.file;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.file.service.FileStorageService;
import edu.bjfu.senzhi.backend.module.file.service.impl.FileServiceImpl;
import edu.bjfu.senzhi.backend.module.file.support.FileStore;
import edu.bjfu.senzhi.backend.module.file.support.InMemorySysFileMapper;
import edu.bjfu.senzhi.backend.module.file.support.InMemorySysFileRelationMapper;
import edu.bjfu.senzhi.backend.module.file.vo.FileDownload;
import edu.bjfu.senzhi.backend.module.file.vo.FileVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileServiceTest {

    @TempDir
    Path tempDir;

    private FileStore store;
    private FileServiceImpl service;

    @BeforeEach
    void setUp() {
        store = new FileStore();
        service = new FileServiceImpl(
                new InMemorySysFileMapper(store),
                new InMemorySysFileRelationMapper(store),
                new FileStorageService(tempDir.toString()));
    }

    @AfterEach
    void clearContext() {
        AuthContext.clear();
    }

    private static void actAs(long userId, RoleCode... roles) {
        Set<String> codes = new HashSet<>();
        for (RoleCode role : roles) {
            codes.add(role.getCode());
        }
        AuthContext.set(new LoginUser(userId, "u" + userId, "用户" + userId,
                codes, false, Collections.emptySet()));
    }

    private static MockMultipartFile png(String name) {
        return new MockMultipartFile("file", name, "image/png", new byte[]{1, 2, 3});
    }

    @Test
    void uploadDefaultsToPrivateAndRecordsUploader() {
        actAs(9L, RoleCode.USER);

        FileVO vo = service.upload(png("photo.png"), null, null);

        assertNotNull(vo.getId());
        assertEquals("PRIVATE", vo.getAccessScope());
        assertEquals(9L, vo.getUploaderId());
        assertEquals("IMAGE", vo.getMediaCategory());
        assertEquals("photo.png", vo.getOriginalName());
    }

    @Test
    void uploadAcceptsExplicitPublicScope() {
        actAs(9L, RoleCode.USER);

        FileVO vo = service.upload(png("share.png"), "public", null);

        assertEquals("PUBLIC", vo.getAccessScope());
    }

    @Test
    void privateFileIsNotReadableByAnotherUser() {
        actAs(9L, RoleCode.USER);
        FileVO vo = service.upload(png("secret.png"), null, null);

        actAs(10L, RoleCode.USER);
        BizException ex = assertThrows(BizException.class, () -> service.getMeta(vo.getId()));

        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void privateFileIsReadableByUploaderAndAdmin() {
        actAs(9L, RoleCode.USER);
        FileVO vo = service.upload(png("secret.png"), null, null);

        assertNotNull(service.getMeta(vo.getId()));

        actAs(2L, RoleCode.SYS_ADMIN);
        assertNotNull(service.getMeta(vo.getId()));
    }

    @Test
    void publicFileIsReadableAnonymously() {
        store.addFile(1L, "public.png", "2026/12/public.png", "IMAGE",
                "image/png", "PUBLIC", 9L, null, 0);
        AuthContext.clear();

        assertNotNull(service.getMeta(1L));
    }

    @Test
    void deletedFileIsReportedAsNotFound() {
        store.addFile(2L, "gone.png", "2026/12/gone.png", "IMAGE",
                "image/png", "PUBLIC", 9L, null, 1);
        AuthContext.clear();

        BizException ex = assertThrows(BizException.class, () -> service.getMeta(2L));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void uploaderCanOpenDownloadStream() {
        actAs(9L, RoleCode.USER);
        FileVO vo = service.upload(png("down.png"), null, null);

        FileDownload download = service.openDownload(vo.getId());

        assertEquals("down.png", download.getOriginalName());
        assertEquals(3L, download.getContentLength());
        assertTrue(download.getPath().toFile().exists());
    }

    @Test
    void bindingIsIdempotentAndUpdatesSortOrder() {
        actAs(9L, RoleCode.USER);
        FileVO vo = service.upload(png("bind.png"), null, null);

        service.bindToBiz(vo.getId(), "SPECIES", 100L, 1);
        service.bindToBiz(vo.getId(), "SPECIES", 100L, 5);

        assertEquals(1, store.relations.size(), "同一 bizType+bizId+fileId 必须幂等");
        assertEquals(5, store.relations.values().iterator().next().getSortOrder());
    }

    @Test
    void deletingBoundFileIsRejected() {
        actAs(9L, RoleCode.USER);
        FileVO vo = service.upload(png("used.png"), null, null);
        service.bindToBiz(vo.getId(), "SPECIES", 100L, 0);

        BizException ex = assertThrows(BizException.class, () -> service.deleteLogical(vo.getId()));

        assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("SPECIES#100"), "失败原因需说明引用方");
    }

    @Test
    void uploaderCanDeleteUnboundFile() {
        actAs(9L, RoleCode.USER);
        FileVO vo = service.upload(png("temp.png"), null, null);

        service.deleteLogical(vo.getId());

        assertEquals(ErrorCode.NOT_FOUND.getCode(),
                assertThrows(BizException.class, () -> service.getMeta(vo.getId())).getCode());
    }

    @Test
    void nonOwnerCannotBindOrDelete() {
        actAs(9L, RoleCode.USER);
        FileVO vo = service.upload(png("mine.png"), null, null);

        actAs(10L, RoleCode.USER);
        assertEquals(ErrorCode.FORBIDDEN.getCode(),
                assertThrows(BizException.class,
                        () -> service.bindToBiz(vo.getId(), "SPECIES", 1L, 0)).getCode());
        assertEquals(ErrorCode.FORBIDDEN.getCode(),
                assertThrows(BizException.class, () -> service.deleteLogical(vo.getId())).getCode());
    }

    @Test
    void listByBizHidesUnreadableFiles() {
        actAs(9L, RoleCode.USER);
        FileVO mine = service.upload(png("mine.png"), null, null);
        service.bindToBiz(mine.getId(), "SPECIES", 200L, 0);

        actAs(10L, RoleCode.USER);
        FileVO other = service.upload(png("other.png"), null, null);
        service.bindToBiz(other.getId(), "SPECIES", 200L, 1);

        actAs(9L, RoleCode.USER);
        List<FileVO> visible = service.listByBiz("SPECIES", 200L);

        assertEquals(Arrays.asList(mine.getId()), visible.stream().map(FileVO::getId).collect(java.util.stream.Collectors.toList()),
                "只能看到自己有权访问的文件");
    }

    @Test
    void orgUploadRequiresOrganizationAndMembership() {
        actAs(9L, RoleCode.USER);
        assertEquals(ErrorCode.BAD_REQUEST.getCode(),
                assertThrows(BizException.class,
                        () -> service.upload(png("org.png"), "ORG", null)).getCode());

        LoginUser memberOf77 = new LoginUser(9L, "member", "成员",
                Collections.singleton(RoleCode.USER.getCode()), false, Collections.singleton(77L));
        AuthContext.set(memberOf77);
        assertEquals(ErrorCode.FORBIDDEN.getCode(),
                assertThrows(BizException.class,
                        () -> service.upload(png("org.png"), "ORG", 99L)).getCode());

        assertEquals("ORG", service.upload(png("org.png"), "ORG", 77L).getAccessScope());
    }

    @Test
    void orgScopeRequiresMatchingOrganization() {
        store.addFile(3L, "org.png", "2026/12/org.png", "IMAGE",
                "image/png", "ORG", 9L, 77L, 0);
        LoginUser withOrg = new LoginUser(10L, "member", "成员",
                Collections.singleton(RoleCode.USER.getCode()), false, Collections.singleton(77L));
        AuthContext.set(withOrg);

        assertNotNull(service.getMeta(3L));

        AuthContext.set(new LoginUser(11L, "outsider", "外部",
                Collections.singleton(RoleCode.USER.getCode()), false, Collections.emptySet()));
        assertEquals(ErrorCode.FORBIDDEN.getCode(),
                assertThrows(BizException.class, () -> service.getMeta(3L)).getCode());
    }
}
