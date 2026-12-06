package edu.bjfu.senzhi.backend.module.community.mapper;

import edu.bjfu.senzhi.backend.module.community.dto.ReportQuery;
import edu.bjfu.senzhi.backend.module.community.entity.CommunityReport;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface CommunityReportMapper {
    int insert(CommunityReport report);
    CommunityReport selectById(@Param("id") Long id);
    CommunityReport selectByIdForUpdate(@Param("id") Long id);
    long countPendingByReporterTarget(@Param("reporterId") Long reporterId,
                                      @Param("targetType") String targetType,
                                      @Param("targetId") Long targetId);
    List<CommunityReport> selectPage(@Param("q") ReportQuery query);
    long countPage(@Param("q") ReportQuery query);
    int updateHandle(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("handlerId") Long handlerId,
                     @Param("note") String note,
                     @Param("handledAt") LocalDateTime handledAt);
}
