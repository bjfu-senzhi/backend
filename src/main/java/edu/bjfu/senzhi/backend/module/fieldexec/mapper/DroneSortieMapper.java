package edu.bjfu.senzhi.backend.module.fieldexec.mapper;

import edu.bjfu.senzhi.backend.module.fieldexec.entity.DroneSortie;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 无人机架次 Mapper（表 field_drone_sortie，M8 独享写入，加分项）。 */
public interface DroneSortieMapper {

    int insert(DroneSortie sortie);

    DroneSortie selectById(@Param("id") Long id);

    List<DroneSortie> selectByTask(@Param("taskId") Long taskId,
                                   @Param("unitId") Long unitId,
                                   @Param("admin") boolean admin);

    long countByTask(@Param("taskId") Long taskId);
}
