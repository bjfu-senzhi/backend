package edu.bjfu.senzhi.backend.module.file.support;

import edu.bjfu.senzhi.backend.module.file.entity.SysFile;
import edu.bjfu.senzhi.backend.module.file.mapper.SysFileMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * {@link SysFileMapper} 的内存实现，仅用于单元测试。
 */
public class InMemorySysFileMapper implements SysFileMapper {

    private final FileStore store;

    public InMemorySysFileMapper(FileStore store) {
        this.store = store;
    }

    @Override
    public SysFile selectById(Long id) {
        SysFile file = store.files.get(id);
        return (file == null || deleted(file)) ? null : file;
    }

    @Override
    public int insert(SysFile file) {
        if (file.getId() == null) {
            file.setId(store.nextFileSeq());
        }
        if (file.getIsDeleted() == null) {
            file.setIsDeleted(0);
        }
        file.setCreatedAt(LocalDateTime.now());
        store.files.put(file.getId(), file);
        return 1;
    }

    @Override
    public int logicDelete(Long id) {
        SysFile file = selectById(id);
        if (file == null) {
            return 0;
        }
        file.setIsDeleted(1);
        return 1;
    }

    @Override
    public List<SysFile> selectByBiz(String bizType, Long bizId) {
        return store.relations.values().stream()
                .filter(relation -> bizType.equals(relation.getBizType())
                        && bizId.equals(relation.getBizId()))
                .sorted((left, right) -> Integer.compare(
                        left.getSortOrder() == null ? 0 : left.getSortOrder(),
                        right.getSortOrder() == null ? 0 : right.getSortOrder()))
                .map(relation -> store.files.get(relation.getFileId()))
                .filter(file -> file != null && !deleted(file))
                .collect(Collectors.toList());
    }

    private static boolean deleted(SysFile file) {
        return file.getIsDeleted() != null && file.getIsDeleted() == 1;
    }
}
