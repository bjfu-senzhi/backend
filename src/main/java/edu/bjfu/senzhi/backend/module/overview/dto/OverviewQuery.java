package edu.bjfu.senzhi.backend.module.overview.dto;
import edu.bjfu.senzhi.backend.common.api.PageQuery;
public class OverviewQuery extends PageQuery {
 private String startDate,endDate,bioType="ALL"; private Long orgId,areaId;
 public OverviewQuery(){setPageSize(10);} public String getStartDate(){return startDate;} public void setStartDate(String v){startDate=v;}
 public String getEndDate(){return endDate;} public void setEndDate(String v){endDate=v;} public String getBioType(){return bioType;} public void setBioType(String v){bioType=v;}
 public Long getOrgId(){return orgId;} public void setOrgId(Long v){orgId=v;} public Long getAreaId(){return areaId;} public void setAreaId(Long v){areaId=v;}
}
