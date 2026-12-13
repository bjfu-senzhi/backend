package edu.bjfu.senzhi.backend.module.audit.mapper;

import edu.bjfu.senzhi.backend.module.audit.entity.ApiConfig;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 接口配置数据库操作接口。
 * 负责定义 sys_api_config 表的基本操作。
 */
public interface ApiConfigMapper {

    // 新增一条接口配置
    int insert(ApiConfig record);

    // 根据接口类型和启用状态统计配置数量
    long count(@Param("apiType") String apiType,
               @Param("enabled") Integer enabled);

    // 分页查询接口配置
    List<ApiConfig> list(
            @Param("apiType") String apiType,
            @Param("enabled") Integer enabled,
            @Param("offset") long offset,
            @Param("size") int size
    );

    // 根据编号查询接口配置
    ApiConfig findById(@Param("id") Long id);

    // 修改接口配置
    int update(ApiConfig record);

    // 逻辑删除接口配置
    int delete(@Param("id") Long id,
               @Param("updatedBy") Long updatedBy);
}
