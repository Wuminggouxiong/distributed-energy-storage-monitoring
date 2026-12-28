package com.desslms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.desslms.entity.BatteryData;
import com.desslms.vo.DashboardOverviewVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface BatteryDataMapper extends BaseMapper<BatteryData> {

    @Select("SELECT * FROM battery_data WHERE device_id = #{deviceId} ORDER BY collect_time DESC, id DESC LIMIT 1")
    BatteryData selectLatestByDeviceId(@Param("deviceId") Long deviceId);

    @Select("""
            <script>
            SELECT * FROM (
                SELECT * FROM battery_data
                WHERE device_id = #{deviceId}
                <if test="startTime != null">AND collect_time &gt;= #{startTime}</if>
                <if test="endTime != null">AND collect_time &lt;= #{endTime}</if>
                ORDER BY collect_time DESC, id DESC
                <if test="limit != null">LIMIT #{limit}</if>
            ) recent
            ORDER BY collect_time ASC, id ASC
            </script>
            """)
    List<BatteryData> selectHistory(@Param("deviceId") Long deviceId,
                                    @Param("startTime") LocalDateTime startTime,
                                    @Param("endTime") LocalDateTime endTime,
                                    @Param("limit") Integer limit);

    @Select("SELECT * FROM battery_data WHERE device_id = #{deviceId} ORDER BY collect_time DESC, id DESC LIMIT #{limit}")
    List<BatteryData> selectRecent(@Param("deviceId") Long deviceId, @Param("limit") int limit);

    @Select("""
            SELECT ROUND(AVG(latest.soh), 2)
            FROM (
                SELECT soh, ROW_NUMBER() OVER (PARTITION BY device_id ORDER BY collect_time DESC, id DESC) AS rn
                FROM battery_data
            ) latest
            WHERE latest.rn = 1
            """)
    BigDecimal selectAverageLatestSoh();

    @Select("""
            SELECT d.id AS device_id, d.device_code, d.device_name, s.station_name,
                   d.status AS device_status, latest.soh
            FROM (
                SELECT device_id, soh, ROW_NUMBER() OVER (PARTITION BY device_id ORDER BY collect_time DESC, id DESC) AS rn
                FROM battery_data
            ) latest
            JOIN energy_device d ON d.id = latest.device_id
            JOIN station s ON s.id = d.station_id
            WHERE latest.rn = 1 AND d.deleted = 0 AND d.device_type = 'BATTERY'
            ORDER BY latest.soh ASC, d.id ASC
            LIMIT #{limit}
            """)
    List<DashboardOverviewVO.HealthRankItem> selectHealthRanking(@Param("limit") int limit);
}
