package edu.bjfu.senzhi.backend.module.overview.vo;
import edu.bjfu.senzhi.backend.common.api.PageResult; import java.io.Serializable; import java.util.*;
public class OverviewDashboardVO implements Serializable {
 private static final long serialVersionUID=1L; private String startDate,endDate,generatedAt; private Map<String,Object> summary;
 private List<Map<String,Object>> taskStatusStats,observationTrend,sampleTypeStats,speciesSampleStats,mapPoints; private PageResult<Map<String,Object>> details;
 public String getStartDate(){return startDate;} public void setStartDate(String v){startDate=v;} public String getEndDate(){return endDate;} public void setEndDate(String v){endDate=v;}
 public String getGeneratedAt(){return generatedAt;} public void setGeneratedAt(String v){generatedAt=v;} public Map<String,Object> getSummary(){return summary;} public void setSummary(Map<String,Object> v){summary=v;}
 public List<Map<String,Object>> getTaskStatusStats(){return taskStatusStats;} public void setTaskStatusStats(List<Map<String,Object>> v){taskStatusStats=v;}
 public List<Map<String,Object>> getObservationTrend(){return observationTrend;} public void setObservationTrend(List<Map<String,Object>> v){observationTrend=v;}
 public List<Map<String,Object>> getSampleTypeStats(){return sampleTypeStats;} public void setSampleTypeStats(List<Map<String,Object>> v){sampleTypeStats=v;}
 public List<Map<String,Object>> getSpeciesSampleStats(){return speciesSampleStats;} public void setSpeciesSampleStats(List<Map<String,Object>> v){speciesSampleStats=v;}
 public List<Map<String,Object>> getMapPoints(){return mapPoints;} public void setMapPoints(List<Map<String,Object>> v){mapPoints=v;}
 public PageResult<Map<String,Object>> getDetails(){return details;} public void setDetails(PageResult<Map<String,Object>> v){details=v;}
}
