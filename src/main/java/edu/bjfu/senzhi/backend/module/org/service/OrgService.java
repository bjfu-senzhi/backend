package edu.bjfu.senzhi.backend.module.org.service;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.module.org.dto.MemberQuery;
import edu.bjfu.senzhi.backend.module.org.dto.MemberSaveRequest;
import edu.bjfu.senzhi.backend.module.org.dto.OrgQuery;
import edu.bjfu.senzhi.backend.module.org.dto.OrgSaveRequest;
import edu.bjfu.senzhi.backend.module.org.dto.ProjectQuery;
import edu.bjfu.senzhi.backend.module.org.dto.ProjectSaveRequest;
import edu.bjfu.senzhi.backend.module.org.vo.OrgMemberVO;
import edu.bjfu.senzhi.backend.module.org.vo.OrganizationVO;
import edu.bjfu.senzhi.backend.module.org.vo.ProjectVO;

import java.util.List;

public interface OrgService {
    PageResult<OrganizationVO> pageOrganizations(OrgQuery query, OrgAccessScope scope);
    OrganizationVO organizationDetail(Long id, OrgAccessScope scope);
    Long createOrganization(OrgSaveRequest request);
    void updateOrganization(Long id, OrgSaveRequest request);
    void deleteOrganization(Long id, OrgAccessScope scope);
    BatchDeleteResult batchDeleteOrganizations(List<Long> ids, OrgAccessScope scope);

    PageResult<OrgMemberVO> pageMembers(Long orgId, MemberQuery query, OrgAccessScope scope);
    Long addMember(Long orgId, MemberSaveRequest request, OrgAccessScope scope);
    void updateMember(Long orgId, Long memberId, MemberSaveRequest request, OrgAccessScope scope);

    PageResult<ProjectVO> pageProjects(ProjectQuery query, OrgAccessScope scope);
    ProjectVO projectDetail(Long id, OrgAccessScope scope);
    Long createProject(ProjectSaveRequest request, OrgAccessScope scope);
    void updateProject(Long id, ProjectSaveRequest request, OrgAccessScope scope);
    void deleteProject(Long id, OrgAccessScope scope);
    BatchDeleteResult batchDeleteProjects(List<Long> ids, OrgAccessScope scope);
}
