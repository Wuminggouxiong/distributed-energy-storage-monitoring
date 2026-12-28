package com.desslms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.desslms.entity.SysUser;
import com.desslms.vo.AssigneeVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<SysUser> {

    @Select("""
            SELECT DISTINCT u.id, u.username, u.real_name,
                   GROUP_CONCAT(DISTINCT r.role_name ORDER BY r.id SEPARATOR '、') AS role_names
            FROM sys_user u
            JOIN sys_user_role ur ON ur.user_id = u.id
            JOIN sys_role r ON r.id = ur.role_id
            WHERE u.deleted = 0 AND u.status = 'ENABLED'
              AND r.role_code IN ('ADMIN', 'OPERATOR')
            GROUP BY u.id, u.username, u.real_name
            ORDER BY u.id
            """)
    List<AssigneeVO> selectAssignees();

    @Select("SELECT u.* FROM sys_user u JOIN sys_user_role ur ON ur.user_id = u.id " +
            "JOIN sys_role r ON r.id = ur.role_id WHERE u.id = #{userId} AND r.role_code = #{roleCode} AND u.deleted = 0 LIMIT 1")
    SysUser selectByIdAndRole(@Param("userId") Long userId, @Param("roleCode") String roleCode);
}
