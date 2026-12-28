package com.desslms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.desslms.entity.MaintenanceOrder;
import com.desslms.vo.MaintenanceOrderVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface MaintenanceOrderMapper extends BaseMapper<MaintenanceOrder> {

    @Select("""
            <script>
            SELECT o.id, o.order_no, o.device_id, d.device_code, d.device_name, s.station_name,
                   o.alarm_id, o.title, o.description, o.status, o.priority,
                   o.assignee_id, au.real_name AS assignee_name,
                   o.created_by, cu.real_name AS creator_name,
                   o.completed_at, o.created_at, o.updated_at
            FROM maintenance_order o
            JOIN energy_device d ON d.id = o.device_id
            JOIN station s ON s.id = d.station_id
            LEFT JOIN sys_user au ON au.id = o.assignee_id
            JOIN sys_user cu ON cu.id = o.created_by
            WHERE 1 = 1
            <if test="keyword != null and keyword != ''">
                AND (o.order_no LIKE CONCAT('%', #{keyword}, '%')
                     OR o.title LIKE CONCAT('%', #{keyword}, '%')
                     OR d.device_name LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            <if test="status != null and status != ''">AND o.status = #{status}</if>
            <if test="priority != null and priority != ''">AND o.priority = #{priority}</if>
            <if test="deviceId != null">AND o.device_id = #{deviceId}</if>
            <if test="assigneeId != null">AND o.assignee_id = #{assigneeId}</if>
            ORDER BY FIELD(o.status, 'PENDING', 'PROCESSING', 'COMPLETED', 'CANCELLED'), o.created_at DESC
            </script>
            """)
    IPage<MaintenanceOrderVO> selectOrderPage(Page<MaintenanceOrderVO> page,
                                              @Param("keyword") String keyword,
                                              @Param("status") String status,
                                              @Param("priority") String priority,
                                              @Param("deviceId") Long deviceId,
                                              @Param("assigneeId") Long assigneeId);

    @Select("""
            SELECT o.id, o.order_no, o.device_id, d.device_code, d.device_name, s.station_name,
                   o.alarm_id, o.title, o.description, o.status, o.priority,
                   o.assignee_id, au.real_name AS assignee_name,
                   o.created_by, cu.real_name AS creator_name,
                   o.completed_at, o.created_at, o.updated_at
            FROM maintenance_order o
            JOIN energy_device d ON d.id = o.device_id
            JOIN station s ON s.id = d.station_id
            LEFT JOIN sys_user au ON au.id = o.assignee_id
            JOIN sys_user cu ON cu.id = o.created_by
            WHERE o.id = #{id}
            """)
    MaintenanceOrderVO selectOrderVoById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM maintenance_order WHERE device_id = #{deviceId} AND status IN ('PENDING', 'PROCESSING')")
    long countActiveByDeviceId(@Param("deviceId") Long deviceId);

    @Update("""
            UPDATE maintenance_order
            SET assignee_id = #{assigneeId}, updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{id} AND assignee_id IS NULL AND status = 'PENDING'
            """)
    int claimIfUnassigned(@Param("id") Long id, @Param("assigneeId") Long assigneeId);

    @Update("""
            UPDATE maintenance_order
            SET assignee_id = #{assigneeId},
                status = CASE WHEN status = 'PENDING' THEN 'PROCESSING' ELSE status END,
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{id} AND status NOT IN ('COMPLETED', 'CANCELLED')
            """)
    int assignIfActive(@Param("id") Long id, @Param("assigneeId") Long assigneeId);

    @Update("""
            UPDATE maintenance_order
            SET status = #{targetStatus}, completed_at = #{completedAt}, updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{id} AND status = #{expectedStatus}
            """)
    int updateStatusAsAdmin(@Param("id") Long id,
                            @Param("expectedStatus") String expectedStatus,
                            @Param("targetStatus") String targetStatus,
                            @Param("completedAt") LocalDateTime completedAt);

    @Update("""
            UPDATE maintenance_order
            SET status = #{targetStatus}, completed_at = #{completedAt}, updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{id} AND status = #{expectedStatus} AND assignee_id = #{assigneeId}
            """)
    int updateStatusAsAssignee(@Param("id") Long id,
                               @Param("expectedStatus") String expectedStatus,
                               @Param("targetStatus") String targetStatus,
                               @Param("completedAt") LocalDateTime completedAt,
                               @Param("assigneeId") Long assigneeId);

    @Select("SELECT * FROM maintenance_order WHERE id = #{id} FOR UPDATE")
    MaintenanceOrder selectByIdForUpdate(@Param("id") Long id);
}
