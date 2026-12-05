package edu.bjfu.senzhi.backend.module.auth.service.impl;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.module.auth.dto.GrantRolesRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.UpdateUserStatusRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.UserPageQuery;
import edu.bjfu.senzhi.backend.module.auth.entity.SysRole;
import edu.bjfu.senzhi.backend.module.auth.entity.SysUser;
import edu.bjfu.senzhi.backend.module.auth.enums.UserStatus;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysUserMapper;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysUserRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.service.AdminUserService;
import edu.bjfu.senzhi.backend.module.auth.service.SuperAdminGuard;
import edu.bjfu.senzhi.backend.module.auth.vo.AdminUserVO;
import edu.bjfu.senzhi.backend.module.auth.vo.RoleVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * {@link AdminUserService} 实现。
 *
 * <p>所有会削弱超级管理员数量的写操作都会先获取 {@code FOR UPDATE} 行锁，
 * 再判断“有效超管”是否只剩目标本人，从而在并发场景下也不会出现 0 超管。</p>
 */
@Service
public class AdminUserServiceImpl implements AdminUserService {

    private static final Logger log = LoggerFactory.getLogger(AdminUserServiceImpl.class);

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SuperAdminGuard superAdminGuard;

    public AdminUserServiceImpl(SysUserMapper userMapper,
                                SysRoleMapper roleMapper,
                                SysUserRoleMapper userRoleMapper,
                                SuperAdminGuard superAdminGuard) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.superAdminGuard = superAdminGuard;
    }

    @Override
    public PageResult<AdminUserVO> page(UserPageQuery query) {
        UserPageQuery safeQuery = query == null ? new UserPageQuery() : query;
        long total = userMapper.countPage(safeQuery);
        // 分页回退：请求页超出范围时回退到最后一页
        int page = safeQuery.resolveValidPage(total);
        safeQuery.setPage(page);
        List<SysUser> users = total == 0
                ? Collections.emptyList()
                : userMapper.selectPage(safeQuery);
        List<AdminUserVO> records = users.stream()
                .map(user -> toVO(user, true))
                .collect(Collectors.toList());
        return PageResult.of(records, total, page, safeQuery.getSafePageSize());
    }

    @Override
    public AdminUserVO getDetail(Long userId) {
        return toVO(requireUser(userId), true);
    }

    @Override
    @Transactional
    public void updateStatus(Long userId, UpdateUserStatusRequest request) {
        SysUser user = requireUser(userId);
        Integer targetStatus = request.getStatus();
        if (targetStatus == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "账号状态不能为空");
        }
        if (targetStatus == UserStatus.DISABLED.getCode()
                && !targetStatus.equals(user.getStatus())) {
            superAdminGuard.ensureCanRemoveSuperAdmin(
                    superAdminGuard.lockActiveSuperAdmins(), userId, "停用该账号");
        }
        userMapper.updateStatus(userId, targetStatus);
        log.info("账号状态更新: userId={}, status={}, operator={}",
                userId, targetStatus, AuthContext.getCurrentUserIdOrNull());
    }

    @Override
    @Transactional
    public void grantRoles(Long userId, GrantRolesRequest request) {
        requireUser(userId);
        Set<Long> targetRoleIds = new LinkedHashSet<>(
                request.getRoleIds() == null ? Collections.emptyList() : request.getRoleIds());
        List<SysRole> allRoles = roleMapper.selectAll();
        Map<Long, SysRole> roleIndex = allRoles.stream()
                .collect(Collectors.toMap(SysRole::getId, Function.identity()));

        for (Long roleId : targetRoleIds) {
            if (roleId == null || !roleIndex.containsKey(roleId)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "角色不存在: " + roleId);
            }
        }

        SysRole superRole = allRoles.stream()
                .filter(SysRole::isSuperAdminRole)
                .findFirst()
                .orElseThrow(() -> new BizException(ErrorCode.INTERNAL_ERROR,
                        "系统缺少超级管理员角色定义"));

        Set<Long> currentRoleIds = new LinkedHashSet<>(userRoleMapper.selectRoleIdsByUserId(userId));
        boolean currentIsSuper = currentRoleIds.contains(superRole.getId());
        boolean targetIsSuper = targetRoleIds.contains(superRole.getId());

        if ((currentIsSuper || targetIsSuper) && !AuthContext.isSuperAdmin()) {
            throw new BizException(ErrorCode.FORBIDDEN, "仅超级管理员可变更超级管理员角色");
        }
        if (currentIsSuper && !targetIsSuper) {
            superAdminGuard.ensureCanRemoveSuperAdmin(
                    superAdminGuard.lockActiveSuperAdmins(), userId,
                    "移除该账号的超级管理员角色");
        }

        List<Long> toAdd = new ArrayList<>(targetRoleIds);
        toAdd.removeAll(currentRoleIds);
        List<Long> toRemove = new ArrayList<>(currentRoleIds);
        toRemove.removeAll(targetRoleIds);

        Long operatorId = AuthContext.getCurrentUserIdOrNull();
        if (!toAdd.isEmpty()) {
            userRoleMapper.insertBatch(userId, toAdd, operatorId);
        }
        if (!toRemove.isEmpty()) {
            userRoleMapper.deleteByUserAndRoles(userId, toRemove);
        }
        log.info("角色授权完成: userId={}, roles={}, operator={}",
                userId, targetRoleIds, operatorId);
    }

    @Override
    @Transactional
    public BatchDeleteResult batchDelete(BatchDeleteRequest request) {
        BatchDeleteResult result = new BatchDeleteResult();
        Long currentUserId = AuthContext.getCurrentUserIdOrNull();
        List<Long> activeSuperAdmins = new ArrayList<>(superAdminGuard.lockActiveSuperAdmins());

        for (Long userId : request.getIds()) {
            if (userId == null) {
                result.addFailure(null, null, "用户 ID 不能为空");
                continue;
            }
            if (userId.equals(currentUserId)) {
                result.addFailure(userId, null, "不能删除当前登录账号");
                continue;
            }
            SysUser user = userMapper.selectById(userId);
            if (user == null) {
                result.addFailure(userId, null, "用户不存在或已删除");
                continue;
            }
            if (superAdminGuard.isLastActiveSuperAdmin(activeSuperAdmins, userId)) {
                result.addFailure(userId, user.getUsername(),
                        SuperAdminGuard.buildMessage("删除该账号"));
                continue;
            }
            userMapper.logicDelete(userId);
            result.addSuccess();
            // 同一批次内删除成功后，后续判定必须基于最新剩余超管集合
            activeSuperAdmins.remove(userId);
        }
        log.info("批量删除账号: success={}, fail={}, operator={}",
                result.getSuccessCount(), result.getFailCount(), currentUserId);
        return result;
    }

    @Override
    public List<RoleVO> listRoles() {
        return roleMapper.selectAll().stream().map(role -> {
            RoleVO vo = new RoleVO();
            vo.setId(role.getId());
            vo.setRoleCode(role.getRoleCode());
            vo.setRoleName(role.getRoleName());
            vo.setSuperAdmin(role.isSuperAdminRole());
            vo.setDataScope(role.getDataScope());
            vo.setDescription(role.getDescription());
            return vo;
        }).collect(Collectors.toList());
    }

    private AdminUserVO toVO(SysUser user, boolean includeRoles) {
        AdminUserVO vo = new AdminUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setEmail(user.getEmail());
        vo.setPhone(user.getPhone());
        vo.setAvatarFileId(user.getAvatarFileId());
        vo.setStatus(user.getStatus());
        vo.setLastLoginAt(user.getLastLoginAt());
        vo.setCreatedAt(user.getCreatedAt());
        if (includeRoles) {
            List<SysRole> roles = roleMapper.selectByUserId(user.getId());
            if (roles != null) {
                vo.setRoles(roles.stream().map(this::toRoleVO).collect(Collectors.toList()));
            }
        }
        return vo;
    }

    private RoleVO toRoleVO(SysRole role) {
        RoleVO vo = new RoleVO();
        vo.setId(role.getId());
        vo.setRoleCode(role.getRoleCode());
        vo.setRoleName(role.getRoleName());
        vo.setSuperAdmin(role.isSuperAdminRole());
        vo.setDataScope(role.getDataScope());
        vo.setDescription(role.getDescription());
        return vo;
    }

    private SysUser requireUser(Long userId) {
        SysUser user = userId == null ? null : userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在或已被删除");
        }
        return user;
    }
}
