package edu.bjfu.senzhi.backend.module.file.service.impl;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.file.entity.SysFile;
import edu.bjfu.senzhi.backend.module.file.entity.SysFileRelation;
import edu.bjfu.senzhi.backend.module.file.enums.AccessScope;
import edu.bjfu.senzhi.backend.module.file.mapper.SysFileMapper;
import edu.bjfu.senzhi.backend.module.file.mapper.SysFileRelationMapper;
import edu.bjfu.senzhi.backend.module.file.service.FileService;
import edu.bjfu.senzhi.backend.module.file.service.FileStorageService;
import edu.bjfu.senzhi.backend.module.file.vo.FileDownload;
import edu.bjfu.senzhi.backend.module.file.vo.FileVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/**
 * {@link FileService} 实现。
 *
 * <p>访问控制：{@code PUBLIC} 任何人可读；{@code ORG} 需同单位（M7 提供 org_member 前仅管理员可读）；
 * {@code PRIVATE} 仅上传者本人与管理员可读。管理员指 SUPER_ADMIN 与 SYS_ADMIN。</p>
 */
@Service
public class FileServiceImpl implements FileService {

    private static final Logger log = LoggerFactory.getLogger(FileServiceImpl.class);

    private final SysFileMapper fileMapper;
    private final SysFileRelationMapper relationMapper;
    private final FileStorageService storageService;

    public FileServiceImpl(SysFileMapper fileMapper,
                           SysFileRelationMapper relationMapper,
                           FileStorageService storageService) {
        this.fileMapper = fileMapper;
        this.relationMapper = relationMapper;
        this.storageService = storageService;
    }

    @Override
    @Transactional
    public FileVO upload(MultipartFile file, String accessScope, Long orgId) {
        Long uploaderId = AuthContext.getCurrentUserId();
        AccessScope scope = AccessScope.fromCodeOrDefault(accessScope);
        if (scope == AccessScope.ORG) {
            if (orgId == null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "单位级文件必须指定所属单位");
            }
            // M7 提供 org_member 前 orgIds 恒为空，此时仅校验参数；接入后要求同单位
            java.util.Set<Long> memberOrgIds = AuthContext.requireLoginUser().getOrgIds();
            if (!memberOrgIds.isEmpty() && !memberOrgIds.contains(orgId)) {
                throw new BizException(ErrorCode.FORBIDDEN, "无权向该单位上传文件");
            }
        }

        FileStorageService.StoredFile stored = storageService.store(file);
        SysFile entity = new SysFile();
        entity.setOriginalName(sanitizeOriginalName(file.getOriginalFilename()));
        entity.setStoredName(stored.getStoredName());
        entity.setStoragePath(stored.getStoragePath());
        entity.setFileExt(stored.getFileExt());
        entity.setMimeType(stored.getMimeType());
        entity.setMediaCategory(stored.getMediaCategory());
        entity.setFileSize(stored.getFileSize());
        entity.setSha256Hash(stored.getSha256Hash());
        entity.setAccessScope(scope.getCode());
        entity.setOrgId(scope == AccessScope.ORG ? orgId : null);
        entity.setUploaderId(uploaderId);
        entity.setIsDeleted(0);
        try {
            fileMapper.insert(entity);
        } catch (RuntimeException e) {
            // 落库失败时清理已写入磁盘的文件，避免产生孤儿文件
            storageService.deleteQuietly(stored.getStoragePath());
            throw e;
        }
        log.info("文件上传成功: fileId={}, uploaderId={}, scope={}",
                entity.getId(), uploaderId, scope.getCode());
        return toVO(entity);
    }

    @Override
    public FileVO getMeta(Long fileId) {
        SysFile file = requireFile(fileId);
        assertReadable(file);
        return toVO(file);
    }

    @Override
    public FileDownload openDownload(Long fileId) {
        SysFile file = requireFile(fileId);
        assertReadable(file);
        Path path = storageService.resolve(file.getStoragePath());
        if (!Files.isReadable(path)) {
            throw new BizException(ErrorCode.NOT_FOUND, "文件内容不存在或已被移除");
        }
        long length;
        try {
            length = Files.size(path);
        } catch (IOException e) {
            throw new BizException(ErrorCode.INTERNAL_ERROR, "读取文件大小失败");
        }
        String contentType = file.getMimeType() == null || file.getMimeType().contains("*")
                ? "application/octet-stream"
                : file.getMimeType();
        return new FileDownload(path, contentType, file.getOriginalName(), length);
    }

    @Override
    @Transactional
    public void bindToBiz(Long fileId, String bizType, Long bizId, Integer sortOrder) {
        SysFile file = requireFile(fileId);
        assertWritable(file);
        String safeBizType = bizType == null ? null : bizType.trim();
        if (safeBizType == null || safeBizType.isEmpty() || bizId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "业务类型与业务对象 ID 不能为空");
        }
        int safeSort = sortOrder == null ? 0 : sortOrder;

        SysFileRelation existing = relationMapper.selectByBizAndFile(safeBizType, bizId, fileId);
        if (existing != null) {
            relationMapper.updateSortOrder(existing.getId(), safeSort);
            return;
        }
        SysFileRelation relation = new SysFileRelation();
        relation.setBizType(safeBizType);
        relation.setBizId(bizId);
        relation.setFileId(fileId);
        relation.setSortOrder(safeSort);
        relation.setCreatedBy(AuthContext.getCurrentUserId());
        relationMapper.insert(relation);
    }

    @Override
    public List<FileVO> listByBiz(String bizType, Long bizId) {
        AuthContext.requireLoginUser();
        if (bizType == null || bizType.trim().isEmpty() || bizId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "业务类型与业务对象 ID 不能为空");
        }
        return fileMapper.selectByBiz(bizType.trim(), bizId).stream()
                .filter(this::isReadable)
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteLogical(Long fileId) {
        SysFile file = requireFile(fileId);
        assertWritable(file);
        List<SysFileRelation> relations = relationMapper.selectByFileId(fileId);
        if (relations != null && !relations.isEmpty()) {
            String refs = relations.stream()
                    .map(relation -> relation.getBizType() + "#" + relation.getBizId())
                    .distinct()
                    .collect(Collectors.joining("、"));
            throw new BizException(ErrorCode.CONFLICT,
                    "该文件已被 " + relations.size() + " 个业务对象引用（" + refs + "），无法删除");
        }
        fileMapper.logicDelete(fileId);
        log.info("文件逻辑删除: fileId={}, operator={}", fileId, AuthContext.getCurrentUserIdOrNull());
    }

    private SysFile requireFile(Long fileId) {
        SysFile file = fileId == null ? null : fileMapper.selectById(fileId);
        if (file == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "文件不存在或已被删除");
        }
        return file;
    }

    private void assertReadable(SysFile file) {
        if (!isReadable(file)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权访问该文件");
        }
    }

    private boolean isReadable(SysFile file) {
        AccessScope scope = AccessScope.fromCodeOrDefault(file.getAccessScope());
        if (scope == AccessScope.PUBLIC) {
            return true;
        }
        LoginUser user = AuthContext.get();
        if (user == null) {
            return false;
        }
        if (isAdmin(user)) {
            return true;
        }
        if (scope == AccessScope.PRIVATE) {
            return user.getUserId().equals(file.getUploaderId());
        }
        // ORG：需要与文件所属单位存在成员关系（M7 提供前 user.getOrgIds() 恒为空）
        return file.getOrgId() != null && user.getOrgIds().contains(file.getOrgId());
    }

    private void assertWritable(SysFile file) {
        LoginUser user = AuthContext.requireLoginUser();
        if (isAdmin(user) || user.getUserId().equals(file.getUploaderId())) {
            return;
        }
        throw new BizException(ErrorCode.FORBIDDEN, "仅上传者或管理员可执行该操作");
    }

    private static boolean isAdmin(LoginUser user) {
        return user.isSuperAdmin() || user.hasRole(RoleCode.SYS_ADMIN);
    }

    private static String sanitizeOriginalName(String originalName) {
        if (originalName == null || originalName.trim().isEmpty()) {
            return "unnamed";
        }
        String name = originalName.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        String base = slash >= 0 ? name.substring(slash + 1) : name;
        base = base.replaceAll("[\\r\\n\\t]", "").trim();
        if (base.isEmpty()) {
            return "unnamed";
        }
        return base.length() > 255 ? base.substring(0, 255) : base;
    }

    private FileVO toVO(SysFile file) {
        FileVO vo = new FileVO();
        vo.setId(file.getId());
        vo.setOriginalName(file.getOriginalName());
        vo.setFileExt(file.getFileExt());
        vo.setMimeType(file.getMimeType());
        vo.setMediaCategory(file.getMediaCategory());
        vo.setFileSize(file.getFileSize());
        vo.setAccessScope(file.getAccessScope());
        vo.setOrgId(file.getOrgId());
        vo.setUploaderId(file.getUploaderId());
        vo.setCreatedAt(file.getCreatedAt());
        return vo;
    }
}
