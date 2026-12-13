package edu.bjfu.senzhi.backend.module.overview.controller;
import edu.bjfu.senzhi.backend.common.api.*; import edu.bjfu.senzhi.backend.common.security.*; import edu.bjfu.senzhi.backend.module.overview.dto.*; import edu.bjfu.senzhi.backend.module.overview.service.OverviewService; import edu.bjfu.senzhi.backend.module.overview.vo.OverviewDashboardVO;
import org.springframework.web.bind.annotation.*; import javax.validation.Valid; import java.util.Map;
@RestController @RequestMapping("/api/admin/overview") @RequireRoles(RoleCode.SUPER_ADMIN)
public class OverviewController {
 private final OverviewService service; public OverviewController(OverviewService service){this.service=service;}
 @GetMapping public Result<OverviewDashboardVO> dashboard(@Valid OverviewQuery q){return Result.ok(service.dashboard(q));}
 @GetMapping("/filters") public Result<Map<String,Object>> filters(@RequestParam(value="orgId",required=false) Long orgId){return Result.ok(service.filterOptions(orgId));}
 @GetMapping("/species/{speciesId}/samples") public Result<PageResult<Map<String,Object>>> samples(@PathVariable("speciesId") Long id,@Valid OverviewSampleQuery q){return Result.ok(service.speciesSamples(id,q));}
}
