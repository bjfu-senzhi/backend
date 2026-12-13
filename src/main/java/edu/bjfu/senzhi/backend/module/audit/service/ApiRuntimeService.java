package edu.bjfu.senzhi.backend.module.audit.service;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.audit.entity.ApiConfig;
import edu.bjfu.senzhi.backend.module.audit.mapper.ApiConfigMapper;
import org.springframework.stereotype.Service;

/** M3/M4 只通过此服务读取执行配置；不增加任何公开密钥接口。 */
@Service
public class ApiRuntimeService {
    private final ApiConfigMapper mapper;
    private final ApiKeyCrypto crypto;

    public ApiRuntimeService(ApiConfigMapper mapper, ApiKeyCrypto crypto) {
        this.mapper = mapper;
        this.crypto = crypto;
    }

    /** 无配置时保持原有模拟模式；存在配置但全部停用时禁止执行。 */
    public ApiConfig resolve(String type) {
        if (!"QA".equals(type) && !"IDENTIFY".equals(type) && !"AUDIO".equals(type)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "接口类型不合法");
        }
        ApiConfig config = mapper.selectRuntime(type);
        if (config == null) {
            config = new ApiConfig();
            config.setApiType(type);
            config.setCallMode("MOCK");
            config.setEnabled(1);
            config.setTimeoutMs(10000);
        }
        if (!Integer.valueOf(1).equals(config.getEnabled())) {
            throw new BizException(ErrorCode.CONFLICT, "该类型接口已停用");
        }
        return config;
    }

    /** 目前原业务仅有模拟引擎。REAL 不允许悄悄降级为模拟结果。 */
    public void requireMock(String type) {
        ApiConfig config = resolve(type);
        if (!"MOCK".equals(config.getCallMode())) {
            throw new BizException(ErrorCode.CONFLICT, "当前未接入真实接口适配器，请配置 MOCK 模式");
        }
    }

    /** 预留给真实厂商适配器的服务端解密入口，禁止由 Controller 调用或打印。 */
    public String readRealKey(ApiConfig config) {
        if (config == null || !Integer.valueOf(1).equals(config.getEnabled())
                || !"REAL".equals(config.getCallMode()) || config.getApiKeyEncrypted() == null
                || config.getApiKeyEncrypted().isEmpty()) {
            throw new BizException(ErrorCode.CONFLICT, "真实接口密钥未配置");
        }
        return crypto.decrypt(config.getApiKeyEncrypted());
    }
}
