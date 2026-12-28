package com.desslms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.desslms.entity.MaintenanceRecord;
import com.desslms.vo.MaintenanceRecordVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface MaintenanceRecordMapper extends BaseMapper<MaintenanceRecord> {

    @Select("""
            SELECT mr.id, mr.order_id, mr.operator_id, u.real_name AS operator_name,
                   mr.action_type, mr.content, mr.created_at
            FROM maintenance_record mr
            JOIN sys_user u ON u.id = mr.operator_id
            WHERE mr.order_id = #{orderId}
            ORDER BY mr.created_at ASC, mr.id ASC
            """)
    List<MaintenanceRecordVO> selectByOrderId(@Param("orderId") Long orderId);
}
