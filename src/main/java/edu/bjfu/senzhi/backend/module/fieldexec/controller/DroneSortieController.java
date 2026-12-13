package edu.bjfu.senzhi.backend.module.fieldexec.controller;

import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.DroneSortieRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.entity.DroneSortie;
import edu.bjfu.senzhi.backend.module.fieldexec.service.DroneSortieService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/** 无人机巡查架次接口（M8 加分项）。 */
@RestController
@RequestMapping("/api/field/drone-sorties")
@RequireLogin
public class DroneSortieController {

    private final DroneSortieService droneSortieService;

    public DroneSortieController(DroneSortieService droneSortieService) {
        this.droneSortieService = droneSortieService;
    }

    /** 新增/保存架次（编号在同一任务内唯一）。 */
    @PostMapping
    @AuditLog(bizType = "DRONE_SORTIE", operation = "SAVE", resultId = true)
    public Result<Long> save(@Valid @RequestBody DroneSortieRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok("架次已保存", droneSortieService.save(request, user.getUserId()));
    }

    /** 按任务查架次列表。 */
    @GetMapping
    public Result<List<DroneSortie>> list(@RequestParam("taskId") Long taskId) {
        LoginUser user = AuthContext.requireLoginUser();
        boolean admin = user.isSuperAdmin() || user.hasRole(RoleCode.SYS_ADMIN)
                || user.hasRole(RoleCode.ORG_ADMIN);
        Long unitId = user.getOrgIds().isEmpty() ? null : user.getOrgIds().iterator().next();
        return Result.ok(droneSortieService.listByTask(taskId, unitId, admin));
    }
}
