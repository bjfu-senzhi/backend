package edu.bjfu.senzhi.backend.config;

import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 统一异常处理：确保业务码与 HTTP 状态码保持一致（401/403 语义是本项目验收红线）。
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void forbiddenBusinessCodeMapsToHttp403() {
        ResponseEntity<Result<Void>> response = handler.handleBizException(
                new BizException(ErrorCode.FORBIDDEN));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(403, response.getBody().getCode());
        assertEquals("无权限执行该操作", response.getBody().getMessage());
    }

    @Test
    void unauthorizedBusinessCodeMapsToHttp401() {
        ResponseEntity<Result<Void>> response = handler.handleBizException(
                new BizException(ErrorCode.UNAUTHORIZED));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals(401, response.getBody().getCode());
    }

    @Test
    void conflictMapsToHttp409() {
        ResponseEntity<Result<Void>> response = handler.handleBizException(
                new BizException(ErrorCode.CONFLICT, "系统至少需要保留一名有效超级管理员，无法停用该账号"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().getCode());
        assertEquals("系统至少需要保留一名有效超级管理员，无法停用该账号",
                response.getBody().getMessage());
    }

    @Test
    void nonStandardBusinessCodeFallsBackToBadRequest() {
        ResponseEntity<Result<Void>> response = handler.handleBizException(
                new BizException(10001, "自定义业务错误"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(10001, response.getBody().getCode());
    }
}
