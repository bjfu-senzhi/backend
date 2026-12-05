package edu.bjfu.senzhi.backend.module.species.controller;

import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.species.entity.Taxon;
import edu.bjfu.senzhi.backend.module.species.service.TaxonService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 生物分类树接口（M2）。
 */
@RestController
@RequestMapping("/api/taxa")
public class TaxonController {

    private final TaxonService taxonService;

    public TaxonController(TaxonService taxonService) {
        this.taxonService = taxonService;
    }

    /** 完整分类树：界→门→纲→目→科→属，含各级物种数与完整路径。 */
    @GetMapping("/tree")
    public Result<List<Taxon>> tree() {
        return Result.ok(taxonService.getTree());
    }

    /** 扁平分类列表，供筛选下拉框。 */
    @GetMapping
    public Result<List<Taxon>> list() {
        return Result.ok(taxonService.getFlat());
    }

    /** 节点 + 直接下级（一对多）。 */
    @GetMapping("/{id}")
    public Result<Taxon> node(@PathVariable("id") Long id) {
        Taxon node = taxonService.getNodeWithChildren(id);
        if (node == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "分类节点不存在");
        }
        return Result.ok(node);
    }
}
