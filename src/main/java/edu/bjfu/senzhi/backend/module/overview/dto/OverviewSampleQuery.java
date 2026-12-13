package edu.bjfu.senzhi.backend.module.overview.dto;
public class OverviewSampleQuery extends OverviewQuery { private String sampleType; public OverviewSampleQuery(){setPageSize(20);} public String getSampleType(){return sampleType;} public void setSampleType(String v){sampleType=v;} }
