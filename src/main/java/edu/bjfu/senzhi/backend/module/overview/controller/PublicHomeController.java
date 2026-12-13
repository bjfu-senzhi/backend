package edu.bjfu.senzhi.backend.module.overview.controller;

import edu.bjfu.senzhi.backend.module.overview.service.PublicHomeService;
import edu.bjfu.senzhi.backend.common.api.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

/** 公开首页聚合：无需登录，所有角色均只能取得公开内容。 */
@RestController
@RequestMapping("/api/public/home")
public class PublicHomeController {
    private final PublicHomeService service;

    public PublicHomeController(PublicHomeService service) {
        this.service = service;
    }

    @GetMapping
    public Result<Map<String, Object>> home(@RequestParam(value = "limit", defaultValue = "6") int limit) {
        return Result.ok(service.getHome(limit));
    }
}
