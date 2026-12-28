package com.desslms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.desslms.entity.EnergyDevice;
import com.desslms.vo.DeviceVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface DeviceMapper extends BaseMapper<EnergyDevice> {

    @Select("""
            <script>
            SELECT d.id, d.station_id, s.station_name, d.device_code, d.device_name,
                   d.device_type, d.model, d.rated_capacity, d.commissioned_at,
                   d.status, d.created_at, d.updated_at
            FROM energy_device d
            JOIN station s ON s.id = d.station_id
            WHERE d.deleted = 0
            <if test="keyword != null and keyword != ''">
                AND (d.device_name LIKE CONCAT('%', #{keyword}, '%')
                     OR d.device_code LIKE CONCAT('%', #{keyword}, '%')
                     OR d.model LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            <if test="stationId != null">
                AND d.station_id = #{stationId}
            </if>
            <if test="deviceType != null and deviceType != ''">
                AND d.device_type = #{deviceType}
            </if>
            <if test="status != null and status != ''">
                AND d.status = #{status}
            </if>
            ORDER BY d.created_at DESC, d.id DESC
            </script>
            """)
    IPage<DeviceVO> selectDevicePage(Page<DeviceVO> page,
                                     @Param("keyword") String keyword,
                                     @Param("stationId") Long stationId,
                                     @Param("deviceType") String deviceType,
                                     @Param("status") String status);

    @Select("""
            SELECT d.id, d.station_id, s.station_name, d.device_code, d.device_name,
                   d.device_type, d.model, d.rated_capacity, d.commissioned_at,
                   d.status, d.created_at, d.updated_at
            FROM energy_device d
            JOIN station s ON s.id = d.station_id
            WHERE d.id = #{id} AND d.deleted = 0
            """)
    DeviceVO selectDeviceVoById(@Param("id") Long id);

    @Select("""
            <script>
            SELECT d.id, d.station_id, s.station_name, d.device_code, d.device_name,
                   d.device_type, d.model, d.rated_capacity, d.commissioned_at,
                   d.status, d.created_at, d.updated_at
            FROM energy_device d
            JOIN station s ON s.id = d.station_id
            WHERE d.deleted = 0
            <if test="stationId != null">AND d.station_id = #{stationId}</if>
            <if test="deviceType != null and deviceType != ''">AND d.device_type = #{deviceType}</if>
            ORDER BY d.station_id, d.device_type, d.device_code
            </script>
            """)
    List<DeviceVO> selectDeviceVoList(@Param("stationId") Long stationId,
                                      @Param("deviceType") String deviceType);

    @Select("SELECT * FROM energy_device WHERE deleted = 0 AND device_type = 'BATTERY' AND status = 'ONLINE' ORDER BY id")
    List<EnergyDevice> selectCollectableBatteries();

    @Update("UPDATE energy_device SET status = #{status}, updated_at = CURRENT_TIMESTAMP(3) WHERE id = #{id} AND deleted = 0")
    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
