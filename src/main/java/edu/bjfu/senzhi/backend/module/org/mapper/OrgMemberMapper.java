package edu.bjfu.senzhi.backend.module.org.mapper;

import edu.bjfu.senzhi.backend.module.org.dto.MemberQuery;
import edu.bjfu.senzhi.backend.module.org.entity.OrgMember;
import edu.bjfu.senzhi.backend.module.org.vo.OrgMemberVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 单位成员 Mapper（M7 独享写入 org_member）。 */
public interface OrgMemberMapper {
    List<OrgMemberVO> selectPage(@Param("orgId") Long orgId, @Param("q") MemberQuery q);

    long countPage(@Param("orgId") Long orgId, @Param("q") MemberQuery q);

    OrgMember selectById(@Param("id") Long id);

    OrgMember selectActiveByOrgAndUser(@Param("orgId") Long orgId, @Param("userId") Long userId);

    List<Long> selectActiveOrgIdsByUser(@Param("userId") Long userId);

    List<Long> selectActiveManagedOrgIdsByUser(@Param("userId") Long userId);

    int insert(OrgMember member);

    int update(OrgMember member);

    int reactivate(@Param("orgId") Long orgId,
                   @Param("userId") Long userId,
                   @Param("duty") String duty,
                   @Param("status") String status);

    int markDeleted(@Param("id") Long id);

    long countActiveManagers(@Param("orgId") Long orgId);
}
