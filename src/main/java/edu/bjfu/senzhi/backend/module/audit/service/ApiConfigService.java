package edu.bjfu.senzhi.backend.module.audit.service;

import edu.bjfu.senzhi.backend.common.api.PageQuery;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.module.audit.dto.ApiConfigRequest;
import edu.bjfu.senzhi.backend.module.audit.entity.ApiConfig;
import edu.bjfu.senzhi.backend.module.audit.mapper.ApiConfigMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ApiConfigService {
    private final ApiConfigMapper mapper;
    private final ApiKeyCrypto crypto;

    public ApiConfigService(ApiConfigMapper mapper, ApiKeyCrypto crypto) {
        this.mapper = mapper;
        this.crypto = crypto;
    }

    private Long requireAdmin() {
        Long userId = AuthContext.getCurrentUserId();
        if (!AuthContext.isSuperAdmin()) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return userId;
    }

    private void bad(String message) {
        throw new BizException(ErrorCode.BAD_REQUEST, message);
    }

    private boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private void checkType(String type) {
        if (!"IDENTIFY".equals(type) && !"AUDIO".equals(type) && !"QA".equals(type)) {
            bad("接口类型必须为 IDENTIFY、AUDIO 或 QA");
        }
    }

    private void checkEnabled(Integer enabled) {
        if (enabled == null || (enabled != 0 && enabled != 1)) {
            bad("启用状态必须为0或1");
        }
    }

    private ApiConfig find(Long id) {
        ApiConfig item = mapper.findById(id);
        if (item == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return item;
    }

    // 明确选择允许返回的字段，不把数据库实体直接交给前端。
    private Map<String, Object> view(ApiConfig item) {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("id", item.getId());
        data.put("apiName", item.getApiName());
        data.put("apiType", item.getApiType());
        data.put("apiUrl", item.getApiUrl());
        data.put("modelName", item.getModelName());
        data.put("callMode", item.getCallMode());
        data.put("enabled", item.getEnabled());
        data.put("timeoutMs", item.getTimeoutMs());
        data.put("hasApiKey", Integer.valueOf(1).equals(item.getHasApiKey()));
        data.put("createdAt", item.getCreatedAt());
        data.put("updatedAt", item.getUpdatedAt());
        data.put("updatedBy", item.getUpdatedBy());
        return data;
    }

    @Transactional(readOnly = true)
    public PageResult<Map<String, Object>> list(String apiType, Integer enabled, PageQuery query) {
        requireAdmin();
        if (!blank(apiType)) { checkType(apiType); }
        if (enabled != null) { checkEnabled(enabled); }
        long total = mapper.count(apiType, enabled);
        int page = query.resolveValidPage(total);
        int size = query.getSafePageSize();
        List<ApiConfig> rows = mapper.list(apiType, enabled, (long)(page - 1) * size, size);
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (ApiConfig item : rows) { result.add(view(item)); }
        return PageResult.of(result, total, page, size);
    }

    public Map<String, Object> detail(Long id) {
        requireAdmin();
        return view(find(id));
    }

    private void validate(ApiConfig item, boolean hasKey) {
        if (blank(item.getApiName()) || item.getApiName().length() > 100) {
            bad("接口名称必填且不能超过100字符");
        }
        checkType(item.getApiType());
        if (!"MOCK".equals(item.getCallMode()) && !"REAL".equals(item.getCallMode())) {
            bad("调用模式必须为 MOCK 或 REAL");
        }
        checkEnabled(item.getEnabled());
        if (item.getTimeoutMs() == null || item.getTimeoutMs() < 100 || item.getTimeoutMs() > 120000) {
            bad("超时时间必须在100至120000毫秒之间");
        }
        if (item.getModelName() != null && item.getModelName().length() > 100) {
            bad("模型名称不能超过100字符");
        }
        if (!blank(item.getApiUrl())) {
            if (item.getApiUrl().length() > 512) { bad("接口地址不能超过512字符"); }
            try {
                URI uri = new URI(item.getApiUrl());
                if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                        || uri.getUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null) {
                    bad("接口地址必须为不含账号、查询参数或片段的HTTPS地址");
                }
            } catch (java.net.URISyntaxException e) { bad("接口地址格式不正确"); }
        }
        if ("REAL".equals(item.getCallMode()) && item.getEnabled() == 1) {
            if (blank(item.getApiUrl()) || blank(item.getModelName()) || !hasKey) {
                bad("启用 REAL 配置前必须设置接口地址、模型及密钥");
            }
        }
    }

    // 新增时给默认值；修改时只覆盖用户提供的字段。
    private void apply(ApiConfig item, ApiConfigRequest req) {
        if (req.getApiName() != null) { item.setApiName(req.getApiName().trim()); }
        if (req.getApiType() != null) { item.setApiType(req.getApiType()); }
        if (req.getApiUrl() != null) { item.setApiUrl(req.getApiUrl().trim()); }
        if (req.getModelName() != null) { item.setModelName(req.getModelName().trim()); }
        if (req.getCallMode() != null) { item.setCallMode(req.getCallMode()); }
        if (req.getEnabled() != null) { item.setEnabled(req.getEnabled()); }
        if (req.getTimeoutMs() != null) { item.setTimeoutMs(req.getTimeoutMs()); }
    }

    // null 表示保留原密钥，空串作为 Mapper 的清除标记。
    private String keyChange(ApiConfigRequest req) {
        boolean clear = Boolean.TRUE.equals(req.getClearApiKey());
        if (clear && !blank(req.getApiKey())) { bad("不能同时清除和设置密钥"); }
        if (clear) { return ""; }
        if (blank(req.getApiKey())) { return null; }
        if (req.getApiKey().length() > 4096) { bad("接口密钥过长"); }
        return crypto.encrypt(req.getApiKey());
    }

    @Transactional
    public Map<String, Object> create(ApiConfigRequest req) {
        Long userId = requireAdmin();
        ApiConfig item = new ApiConfig();
        item.setCallMode("MOCK");
        item.setEnabled(0);
        item.setTimeoutMs(10000);
        apply(item, req);
        String changed = keyChange(req);
        boolean hasKey = !blank(changed);
        validate(item, hasKey);
        item.setApiKeyEncrypted(hasKey ? changed : null);
        item.setUpdatedBy(userId);
        mapper.insert(item);
        return view(find(item.getId()));
    }

    @Transactional
    public Map<String, Object> update(Long id, ApiConfigRequest req) {
        Long userId = requireAdmin();
        ApiConfig item = find(id);
        apply(item, req);
        String changed = keyChange(req);
        boolean hasKey = changed == null ? !blank(item.getApiKeyEncrypted()) : !blank(changed);
        validate(item, hasKey);
        // 不换密钥时不重写密文字段。
        item.setApiKeyEncrypted(changed);
        item.setUpdatedBy(userId);
        if (mapper.update(item) == 0) { throw new BizException(ErrorCode.NOT_FOUND); }
        return view(find(id));
    }

    @Transactional
    public void delete(Long id) {
        Long userId = requireAdmin();
        if (mapper.delete(id, userId) == 0) { throw new BizException(ErrorCode.NOT_FOUND); }
    }
}
