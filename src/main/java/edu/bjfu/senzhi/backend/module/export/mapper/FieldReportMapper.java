package edu.bjfu.senzhi.backend.module.export.mapper;

import edu.bjfu.senzhi.backend.module.export.dto.FieldReportQuery;
import edu.bjfu.senzhi.backend.module.export.dto.FieldScope;
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

public interface FieldReportMapper {
    List<Map<String,Object>> rows(@Param("q") FieldReportQuery query, @Param("s") FieldScope scope,
            @Param("kind") String kind, @Param("limit") int limit, @Param("offset") long offset);
    long count(@Param("q") FieldReportQuery query, @Param("s") FieldScope scope, @Param("kind") String kind);
    Map<String,Object> summary(@Param("q") FieldReportQuery query, @Param("s") FieldScope scope);
    Map<String,Object> plan(@Param("q") FieldReportQuery query, @Param("s") FieldScope scope);
    Map<String,Object> readiness(@Param("q") FieldReportQuery query, @Param("s") FieldScope scope);
}
