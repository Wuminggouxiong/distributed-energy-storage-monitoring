package com.desslms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.desslms.entity.BatteryAssessment;
import com.desslms.vo.AssessmentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface AssessmentMapper extends BaseMapper<BatteryAssessment> {

    @Select("SELECT * FROM battery_assessment WHERE device_id = #{deviceId} ORDER BY assessed_at DESC, id DESC LIMIT 1")
    BatteryAssessment selectLatestByDeviceId(@Param("deviceId") Long deviceId);

    @Select("SELECT * FROM battery_assessment WHERE device_id = #{deviceId} ORDER BY assessed_at ASC, id ASC")
    List<BatteryAssessment> selectAllByDeviceId(@Param("deviceId") Long deviceId);

    @Select("""
            <script>
            SELECT a.id, a.device_id, a.rated_capacity_ah, a.actual_capacity_ah, a.soh, a.cycle_count,
                   a.model_name, a.fitted_intercept, a.fitted_slope, a.fit_r_squared,
                   a.predicted_end_cycle, a.rul_cycles, a.rul_days, a.prediction_status, a.note, a.assessed_at
            FROM battery_assessment a
            JOIN energy_device d ON d.id = a.device_id
            WHERE 1 = 1
            <if test="deviceId != null">AND a.device_id = #{deviceId}</if>
            ORDER BY a.assessed_at DESC, a.id DESC
            </script>
            """)
    IPage<AssessmentVO> selectAssessmentPage(Page<AssessmentVO> page, @Param("deviceId") Long deviceId);
}
