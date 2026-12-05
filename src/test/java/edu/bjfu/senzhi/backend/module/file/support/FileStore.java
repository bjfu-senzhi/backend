package edu.bjfu.senzhi.backend.module.file.support;

import edu.bjfu.senzhi.backend.module.file.entity.SysFile;
import edu.bjfu.senzhi.backend.module.file.entity.SysFileRelation;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 测试用内存存储，供 file 模块的 Mapper 桩共享状态。
 */
public class FileStore {

    public final Map<Long, SysFile> files = new LinkedHashMap<>();
    public final Map<Long, SysFileRelation> relations = new LinkedHashMap<>();

    private long fileSeq = 0;
    private long relationSeq = 0;

    public SysFile addFile(Long id, String originalName, String storagePath, String mediaCategory,
                           String mimeType, String accessScope, Long uploaderId, Long orgId, int isDeleted) {
        SysFile file = new SysFile();
        file.setId(id);
        file.setOriginalName(originalName);
        file.setStoredName(storagePath.substring(storagePath.lastIndexOf('/') + 1));
        file.setStoragePath(storagePath);
        file.setFileExt(originalName.substring(originalName.lastIndexOf('.') + 1));
        file.setMimeType(mimeType);
        file.setMediaCategory(mediaCategory);
        file.setFileSize(128L);
        file.setAccessScope(accessScope);
        file.setUploaderId(uploaderId);
        file.setOrgId(orgId);
        file.setIsDeleted(isDeleted);
        file.setCreatedAt(LocalDateTime.now());
        files.put(id, file);
        fileSeq = Math.max(fileSeq, id);
        return file;
    }

    public SysFileRelation addRelation(Long id, String bizType, Long bizId, Long fileId, int sortOrder) {
        SysFileRelation relation = new SysFileRelation();
        relation.setId(id);
        relation.setBizType(bizType);
        relation.setBizId(bizId);
        relation.setFileId(fileId);
        relation.setSortOrder(sortOrder);
        relation.setCreatedBy(1L);
        relation.setCreatedAt(LocalDateTime.now());
        relations.put(id, relation);
        relationSeq = Math.max(relationSeq, id);
        return relation;
    }

    public long nextFileSeq() {
        return ++fileSeq;
    }

    public long nextRelationSeq() {
        return ++relationSeq;
    }
}
