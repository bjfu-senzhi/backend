package edu.bjfu.senzhi.backend.module.species.service;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.module.species.dto.SpeciesQuery;
import edu.bjfu.senzhi.backend.module.species.dto.SpeciesSaveRequest;
import edu.bjfu.senzhi.backend.module.species.entity.Species;

import java.util.List;

/**
 * 物种图鉴服务（M2）。
 */
public interface SpeciesService {

    PageResult<Species> page(SpeciesQuery query);

    /** 详情；userId 为空表示游客，不查询收藏状态 */
    Species getDetail(Long id, Long userId);

    /** 编辑页用：只取数据，不增加浏览量 */
    Species getById(Long id);

    /** 新增，返回新物种 ID */
    Long create(SpeciesSaveRequest request, Long operatorId);

    /** 修改（只更新请求中非空字段） */
    void update(Long id, SpeciesSaveRequest request, Long operatorId);

    void delete(Long id);

    /** 批量逻辑删除：事务 + 成功/失败明细 */
    BatchDeleteResult batchDelete(List<Long> ids);

    /** 收藏/取消收藏，返回操作后是否已收藏 */
    boolean toggleFavorite(Long userId, Long speciesId);

    List<Species> listFavorites(Long userId);
}
