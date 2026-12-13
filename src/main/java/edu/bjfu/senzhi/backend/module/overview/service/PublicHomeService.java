package edu.bjfu.senzhi.backend.module.overview.service;

import edu.bjfu.senzhi.backend.module.overview.mapper.PublicHomeMapper;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class PublicHomeService {
    private final PublicHomeMapper mapper;

    public PublicHomeService(PublicHomeMapper mapper) {
        this.mapper = mapper;
    }

    /** 游客和登录用户采用相同公开口径；不因管理员登录而返回内部数据。 */
    @Transactional(readOnly = true)
    public Map<String, Object> getHome(int limit) {
        if (limit < 1 || limit > 20) {
            throw new BizException(ErrorCode.BAD_REQUEST, "limit 必须在 1 到 20 之间");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("generatedAt", OffsetDateTime.now().toString());
        data.put("stats", mapper.selectStats());
        data.put("recommendedSpecies", mapper.selectRecommendedSpecies(limit));
        data.put("sciencePosts", mapper.selectPublicPosts(true, limit));
        data.put("communityPosts", mapper.selectPublicPosts(false, limit));

        // 当前观察表没有明确的公开授权字段。审核通过不等于同意公开。
        // 采用最小披露策略：不查询或返回观察坐标、边界、轨迹、作业区名称或记录 ID。
        Map<String, Object> locationPolicy = new LinkedHashMap<>();
        locationPolicy.put("mode", "HIDDEN");
        locationPolicy.put("displayText", "现场位置不公开");
        data.put("locationPolicy", locationPolicy);
        return data;
    }
}
