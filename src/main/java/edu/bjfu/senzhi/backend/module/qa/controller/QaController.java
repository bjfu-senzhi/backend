package edu.bjfu.senzhi.backend.module.qa.controller;

import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.module.qa.dto.QaAskRequest;
import edu.bjfu.senzhi.backend.module.qa.service.QaService;
import edu.bjfu.senzhi.backend.module.qa.vo.QaAnswerVO;
import edu.bjfu.senzhi.backend.module.qa.vo.QaMessageVO;
import edu.bjfu.senzhi.backend.module.qa.vo.QaSessionVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 知道问答接口（M3）。
 */
@RestController
@RequestMapping("/api/qa")
@RequireLogin
public class QaController {

    private final QaService qaService;

    public QaController(QaService qaService) {
        this.qaService = qaService;
    }

    /** 提问（可在已有会话中续问）。 */
    @PostMapping("/ask")
    @AuditLog(bizType = "QA", operation = "CALL")
    public Result<QaAnswerVO> ask(@Valid @RequestBody QaAskRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok(qaService.ask(user.getUserId(), request));
    }

    /** 我的会话列表。 */
    @GetMapping("/sessions")
    public Result<List<QaSessionVO>> sessions() {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok(qaService.listSessions(user.getUserId()));
    }

    /** 某会话历史消息（含引用）。 */
    @GetMapping("/messages")
    public Result<List<QaMessageVO>> messages(@RequestParam Long sessionId) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok(qaService.listMessages(user.getUserId(), sessionId));
    }

    /** 删除会话。 */
    @DeleteMapping("/sessions/{id}")
    @AuditLog(bizType = "QA", operation = "DELETE", idArg = 0)
    public Result<Void> delete(@PathVariable Long id) {
        LoginUser user = AuthContext.requireLoginUser();
        qaService.deleteSession(user.getUserId(), id);
        return Result.ok();
    }

    /** 转交专家：携带原问题与补充背景。 */
    @PostMapping("/messages/{messageId}/transfer")
    @AuditLog(bizType = "QA", operation = "TRANSFER", idArg = 0)
    public Result<QaAnswerVO> transfer(@PathVariable Long messageId,
                                       @RequestBody Map<String, String> body) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok(qaService.transferToExpert(user.getUserId(), messageId, body.get("background")));
    }
}
