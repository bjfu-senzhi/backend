package edu.bjfu.senzhi.backend.module.org.mapper;

import edu.bjfu.senzhi.backend.module.org.dto.OrgQuery;
import edu.bjfu.senzhi.backend.module.org.entity.Organization;
import edu.bjfu.senzhi.backend.module.org.vo.OrganizationVO;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/** 单位 Mapper（M7 独享写入 org_organization）。 */
public interface OrganizationMapper {
    List<OrganizationVO> selectPage(@Param("q") OrgQuery q,
                                    @Param("orgIds") Collection<Long> orgIds,
                                    @Param("global") boolean global);

    long countPage(@Param("q") OrgQuery q,
                   @Param("orgIds") Collection<Long> orgIds,
                   @Param("global") boolean global);

    OrganizationVO selectDetail(@Param("id") Long id);

    Organization selectById(@Param("id") Long id);

    Organization selectByCode(@Param("code") String code);

    int insert(Organization organization);

    int update(Organization organization);

    int markDeleted(@Param("id") Long id);

    long countRelatedProjects(@Param("orgId") Long orgId);
}
