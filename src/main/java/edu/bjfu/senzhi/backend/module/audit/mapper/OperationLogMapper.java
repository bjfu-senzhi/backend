package edu.bjfu.senzhi.backend.module.audit.mapper;
import edu.bjfu.senzhi.backend.module.audit.entity.OperationLog;
import edu.bjfu.senzhi.backend.module.audit.dto.AuditPageQuery;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface OperationLogMapper {
    int insert(OperationLog record);
    long count(@Param("q") AuditPageQuery query);
    List<OperationLog> list(@Param("q") AuditPageQuery query, @Param("offset") long offset, @Param("size") int size);
    OperationLog findById(@Param("id") Long id);
    int archive(@Param("id") Long id, @Param("userId") Long userId);
}
