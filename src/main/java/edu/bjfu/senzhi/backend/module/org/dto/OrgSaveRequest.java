package edu.bjfu.senzhi.backend.module.org.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class OrgSaveRequest {
    @NotBlank(message = "单位名称不能为空")
    @Size(max = 100, message = "单位名称不能超过100个字符")
    private String name;

    @NotBlank(message = "单位编码不能为空")
    @Size(max = 50, message = "单位编码不能超过50个字符")
    private String code;

    @Size(max = 500, message = "单位简介不能超过500个字符")
    private String intro;

    private String status;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getIntro() { return intro; }
    public void setIntro(String intro) { this.intro = intro; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
