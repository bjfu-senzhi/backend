package edu.bjfu.senzhi.backend.module.file.support;

import edu.bjfu.senzhi.backend.module.file.entity.SysFileRelation;
import edu.bjfu.senzhi.backend.module.file.mapper.SysFileRelationMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * {@link SysFileRelationMapper} 的内存实现，仅用于单元测试。
 */
public class InMemorySysFileRelationMapper implements SysFileRelationMapper {

    private final FileStore store;

    public InMemorySysFileRelationMapper(FileStore store) {
        this.store = store;
    }

    @Override
    public SysFileRelation selectByBizAndFile(String bizType, Long bizId, Long fileId) {
        return store.relations.values().stream()
                .filter(relation -> bizType.equals(relation.getBizType())
                        && bizId.equals(relation.getBizId())
                        && fileId.equals(relation.getFileId()))
                .findFirst().orElse(null);
    }

    @Override
    public int insert(SysFileRelation relation) {
        if (relation.getId() == null) {
            relation.setId(store.nextRelationSeq());
        }
        if (relation.getSortOrder() == null) {
            relation.setSortOrder(0);
        }
        relation.setCreatedAt(LocalDateTime.now());
        store.relations.put(relation.getId(), relation);
        return 1;
    }

    @Override
    public int updateSortOrder(Long id, Integer sortOrder) {
        SysFileRelation relation = store.relations.get(id);
        if (relation == null) {
            return 0;
        }
        relation.setSortOrder(sortOrder);
        return 1;
    }

    @Override
    public List<SysFileRelation> selectByFileId(Long fileId) {
        return store.relations.values().stream()
                .filter(relation -> fileId.equals(relation.getFileId()))
                .collect(Collectors.toList());
    }
}
