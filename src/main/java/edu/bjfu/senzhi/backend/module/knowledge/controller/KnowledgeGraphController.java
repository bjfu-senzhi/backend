package edu.bjfu.senzhi.backend.module.knowledge.controller;

import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.module.knowledge.service.KgGraphService;
import edu.bjfu.senzhi.backend.module.knowledge.vo.GraphVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 知识关系图谱接口（M3）。
 *
 * <p>三种入口：按物种、按任意知识实体、全局。节点与边均实时由数据库生成。</p>
 */
@RestController
@RequestMapping("/api/kg")
@RequireLogin
public class KnowledgeGraphController {

    private final KgGraphService kgGraphService;

    public KnowledgeGraphController(KgGraphService kgGraphService) {
        this.kgGraphService = kgGraphService;
    }

    /** 以物种为中心：物种ID 为 bio_species.id。 */
    @GetMapping("/graph/species/{speciesId}")
    public Result<GraphVO> bySpecies(@PathVariable Long speciesId) {
        return Result.ok(kgGraphService.graphBySpecies(speciesId));
    }

    /** 以知识实体为中心：点击生境/分类节点后调用。 */
    @GetMapping("/graph/entity")
    public Result<GraphVO> byEntity(@RequestParam Long entityId) {
        return Result.ok(kgGraphService.graphByEntity(entityId));
    }

    /** 全局图谱。 */
    @GetMapping("/graph/global")
    public Result<GraphVO> global() {
        return Result.ok(kgGraphService.graphGlobal());
    }
}
