package com.desslms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.desslms.common.BusinessException;
import com.desslms.common.PageResult;
import com.desslms.dto.ResetPasswordRequest;
import com.desslms.dto.UserCreateRequest;
import com.desslms.dto.UserUpdateRequest;
import com.desslms.entity.SysRole;
import com.desslms.entity.SysUser;
import com.desslms.mapper.RoleMapper;
import com.desslms.mapper.UserMapper;
import com.desslms.mapper.UserRoleMapper;
import com.desslms.vo.AssigneeVO;
import com.desslms.vo.RoleVO;
import com.desslms.vo.UserVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserMapper userMapper, RoleMapper roleMapper, UserRoleMapper userRoleMapper,
                       PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public List<RoleVO> roles() {
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId)).stream()
                .map(role -> new RoleVO(role.getId(), role.getRoleCode(), role.getRoleName(), role.getDescription()))
                .toList();
    }

    public PageResult<UserVO> page(long pageNum, long pageSize, String keyword, String status, String roleCode) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            String value = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getUsername, value)
                    .or().like(SysUser::getRealName, value)
                    .or().like(SysUser::getPhone, value));
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(SysUser::getStatus, status);
        }
        if (roleCode != null && !roleCode.isBlank()) {
            List<Long> userIds = userRoleMapper.selectUserIdsByRoleCode(roleCode);
            if (userIds.isEmpty()) {
                return new PageResult<>(List.of(), 0, pageNum, pageSize);
            }
            wrapper.in(SysUser::getId, userIds);
        }
        wrapper.orderByDesc(SysUser::getCreatedAt);
        IPage<SysUser> page = userMapper.selectPage(new Page<>(Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize))), wrapper);
        List<UserVO> records = page.getRecords().stream().map(this::toVo).toList();
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public UserVO getVo(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        return toVo(user);
    }

    @Transactional
    public UserVO create(UserCreateRequest request) {
        String username = request.username().trim();
        long count = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (count > 0) {
            throw BusinessException.conflict("用户名已存在");
        }
        List<Long> roleIds = resolveRoleIds(request.roleCodes());
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRealName(request.realName().trim());
        user.setPhone(trimToNull(request.phone()));
        user.setEmail(trimToNull(request.email()));
        user.setStatus("ENABLED");
        userMapper.insert(user);
        userRoleMapper.batchInsert(user.getId(), roleIds);
        return getVo(user.getId());
    }

    @Transactional
    public UserVO update(Long id, UserUpdateRequest request) {
        SysUser user = requireUser(id);
        List<Long> roleIds = resolveRoleIds(request.roleCodes());
        user.setRealName(request.realName().trim());
        user.setPhone(trimToNull(request.phone()));
        user.setEmail(trimToNull(request.email()));
        userMapper.updateById(user);
        userRoleMapper.deleteByUserId(id);
        userRoleMapper.batchInsert(id, roleIds);
        return getVo(id);
    }

    @Transactional
    public UserVO updateStatus(Long id, String status, Long currentUserId) {
        if (!"ENABLED".equals(status) && !"DISABLED".equals(status)) {
            throw BusinessException.badRequest("用户状态只能为 ENABLED 或 DISABLED");
        }
        if (id.equals(currentUserId) && "DISABLED".equals(status)) {
            throw BusinessException.badRequest("不能禁用当前登录账号");
        }
        SysUser user = requireUser(id);
        user.setStatus(status);
        userMapper.updateById(user);
        return getVo(id);
    }

    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request) {
        SysUser user = requireUser(id);
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userMapper.updateById(user);
    }

    @Transactional
    public void delete(Long id, Long currentUserId) {
        if (id.equals(currentUserId)) {
            throw BusinessException.badRequest("不能删除当前登录账号");
        }
        requireUser(id);
        userMapper.deleteById(id);
    }

    public List<AssigneeVO> assignees() {
        return userMapper.selectAssignees();
    }

    public SysUser requireUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        return user;
    }

    public UserVO toVo(SysUser user) {
        List<String> roleCodes = userRoleMapper.selectRoleCodesByUserId(user.getId());
        List<String> roleNames = userRoleMapper.selectRoleNamesByUserId(user.getId());
        return new UserVO(user.getId(), user.getUsername(), user.getRealName(), user.getPhone(), user.getEmail(),
                user.getStatus(), roleCodes, roleNames, user.getCreatedAt());
    }

    private List<Long> resolveRoleIds(List<String> roleCodes) {
        Map<String, SysRole> roleMap = new LinkedHashMap<>();
        for (SysRole role : roleMapper.selectList(null)) {
            roleMap.put(role.getRoleCode(), role);
        }
        List<Long> ids = new ArrayList<>();
        for (String roleCode : roleCodes) {
            SysRole role = roleMap.get(roleCode);
            if (role == null) {
                throw BusinessException.badRequest("角色不存在：" + roleCode);
            }
            if (!ids.contains(role.getId())) {
                ids.add(role.getId());
            }
        }
        if (ids.isEmpty()) {
            throw BusinessException.badRequest("至少选择一个角色");
        }
        return ids;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
