package edu.bjfu.senzhi.backend.module.overview.mapper;
import edu.bjfu.senzhi.backend.module.overview.dto.*; import org.apache.ibatis.annotations.Param; import java.util.*;
public interface OverviewMapper {
 Map<String,Object> selectSummary(@Param("q") OverviewQuery q); List<Map<String,Object>> selectTaskStatusStats(@Param("q") OverviewQuery q);
 List<Map<String,Object>> selectObservationTrend(@Param("q") OverviewQuery q); List<Map<String,Object>> selectSampleTypeStats(@Param("q") OverviewQuery q);
 List<Map<String,Object>> selectSpeciesSampleStats(@Param("q") OverviewQuery q);
 List<Map<String,Object>> selectMapPoints(@Param("q") OverviewQuery q); long countObservationDetails(@Param("q") OverviewQuery q);
 List<Map<String,Object>> selectObservationDetails(@Param("q") OverviewQuery q,@Param("offset") long offset,@Param("limit") int limit);
 List<Map<String,Object>> selectOrganizations(); List<Map<String,Object>> selectWorkAreas(@Param("orgId") Long orgId);
 long countSpeciesSamples(@Param("speciesId") Long speciesId,@Param("q") OverviewSampleQuery q);
 List<Map<String,Object>> selectSpeciesSamples(@Param("speciesId") Long speciesId,@Param("q") OverviewSampleQuery q,@Param("offset") long offset,@Param("limit") int limit);
}
