package edu.bjfu.senzhi.backend.module.species.service;

import edu.bjfu.senzhi.backend.module.species.entity.Taxon;

import java.util.List;

/**
 * 生物分类树服务（M2）。
 */
public interface TaxonService {

    /** 完整分类树（含各级已发布物种数、完整路径） */
    List<Taxon> getTree();

    /** 扁平分类列表，供筛选下拉框 */
    List<Taxon> getFlat();

    /** 属级节点，供物种表单选择 */
    List<Taxon> getGenera();

    /** 本节点 + 所有下级节点 id */
    List<Long> getSelfAndDescendants(Long taxonId);

    /** 分类路径文字：动物界 > 脊索动物门 > ... */
    String getPath(Long taxonId);

    /** 节点 + 直接下级（MyBatis 一对多） */
    Taxon getNodeWithChildren(Long id);
}
