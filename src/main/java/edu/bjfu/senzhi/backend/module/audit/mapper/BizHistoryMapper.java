package edu.bjfu.senzhi.backend.module.audit.mapper;
import edu.bjfu.senzhi.backend.module.audit.entity.BizHistory;
import edu.bjfu.senzhi.backend.module.audit.dto.AuditPageQuery;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface BizHistoryMapper {
    int insert(BizHistory record);
    long count(@Param("q") AuditPageQuery query);
    List<BizHistory> list(@Param("q") AuditPageQuery query, @Param("offset") long offset, @Param("size") int size);
    BizHistory findById(@Param("id") Long id);
    int archive(@Param("id") Long id, @Param("userId") Long userId);
}
