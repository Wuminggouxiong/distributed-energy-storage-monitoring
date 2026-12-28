package com.desslms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.desslms.entity.AlarmRecord;
import com.desslms.vo.AlarmStatisticsVO;
import com.desslms.vo.AlarmVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

import java.util.List;

@Mapper
public interface AlarmRecordMapper extends BaseMapper<AlarmRecord> {

    @Select("SELECT * FROM alarm_record WHERE device_id = #{deviceId} AND alarm_type = #{alarmType} " +
            "AND alarm_status IN ('PENDING', 'PROCESSING') ORDER BY id DESC LIMIT 1 FOR UPDATE")
    AlarmRecord selectOpenForUpdate(@Param("deviceId") Long deviceId, @Param("alarmType") String alarmType);

    @Select("""
            <script>
            SELECT a.id, a.device_id, d.device_code, d.device_name, d.station_id, s.station_name,
                   a.alarm_type, a.alarm_level, a.alarm_status, a.message, a.threshold_value, a.actual_value,
                   a.first_triggered_at, a.last_triggered_at, a.trigger_count,
                   a.handled_by, u.real_name AS handler_name, a.handle_note, a.handled_at
            FROM alarm_record a
            JOIN energy_device d ON d.id = a.device_id
            JOIN station s ON s.id = d.station_id
            LEFT JOIN sys_user u ON u.id = a.handled_by
            WHERE 1 = 1
            <if test="deviceId != null">AND a.device_id = #{deviceId}</if>
            <if test="stationId != null">AND d.station_id = #{stationId}</if>
            <if test="alarmType != null and alarmType != ''">AND a.alarm_type = #{alarmType}</if>
            <if test="alarmLevel != null and alarmLevel != ''">AND a.alarm_level = #{alarmLevel}</if>
            <if test="alarmStatus != null and alarmStatus != ''">AND a.alarm_status = #{alarmStatus}</if>
            <if test="keyword != null and keyword != ''">
                AND (d.device_name LIKE CONCAT('%', #{keyword}, '%')
                     OR d.device_code LIKE CONCAT('%', #{keyword}, '%')
                     OR a.message LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            ORDER BY a.last_triggered_at DESC, a.id DESC
            </script>
            """)
    IPage<AlarmVO> selectAlarmPage(Page<AlarmVO> page,
                                   @Param("deviceId") Long deviceId,
                                   @Param("stationId") Long stationId,
                                   @Param("alarmType") String alarmType,
                                   @Param("alarmLevel") String alarmLevel,
                                   @Param("alarmStatus") String alarmStatus,
                                   @Param("keyword") String keyword);

    @Select("""
            SELECT a.id, a.device_id, d.device_code, d.device_name, d.station_id, s.station_name,
                   a.alarm_type, a.alarm_level, a.alarm_status, a.message, a.threshold_value, a.actual_value,
                   a.first_triggered_at, a.last_triggered_at, a.trigger_count,
                   a.handled_by, u.real_name AS handler_name, a.handle_note, a.handled_at
            FROM alarm_record a
            JOIN energy_device d ON d.id = a.device_id
            JOIN station s ON s.id = d.station_id
            LEFT JOIN sys_user u ON u.id = a.handled_by
            WHERE a.id = #{id}
            """)
    AlarmVO selectAlarmVoById(@Param("id") Long id);

    @Select("""
            SELECT a.id, a.device_id, d.device_code, d.device_name, d.station_id, s.station_name,
                   a.alarm_type, a.alarm_level, a.alarm_status, a.message, a.threshold_value, a.actual_value,
                   a.first_triggered_at, a.last_triggered_at, a.trigger_count,
                   a.handled_by, u.real_name AS handler_name, a.handle_note, a.handled_at
            FROM alarm_record a
            JOIN energy_device d ON d.id = a.device_id
            JOIN station s ON s.id = d.station_id
            LEFT JOIN sys_user u ON u.id = a.handled_by
            ORDER BY a.last_triggered_at DESC, a.id DESC
            LIMIT #{limit}
            """)
    List<AlarmVO> selectRecent(@Param("limit") int limit);

    @Select("""
            SELECT COUNT(*) AS total,
                   COALESCE(SUM(alarm_status = 'PENDING'), 0) AS pending,
                   COALESCE(SUM(alarm_status = 'PROCESSING'), 0) AS processing,
                   COALESCE(SUM(alarm_status = 'RESOLVED'), 0) AS resolved,
                   COALESCE(SUM(alarm_status = 'IGNORED'), 0) AS ignored,
                   COALESCE(SUM(alarm_level = 'CRITICAL'), 0) AS critical,
                   COALESCE(SUM(alarm_level = 'WARNING'), 0) AS warning,
                   COALESCE(SUM(alarm_level = 'INFO'), 0) AS info
            FROM alarm_record
            """)
    AlarmStatisticsVO selectStatistics();

    @Select("SELECT COUNT(*) FROM alarm_record WHERE device_id = #{deviceId} AND alarm_status IN ('PENDING', 'PROCESSING')")
    long countOpenByDeviceId(@Param("deviceId") Long deviceId);

    @Update("""
            UPDATE alarm_record
            SET alarm_status = 'RESOLVED', handle_note = #{note}, handled_at = #{handledAt}
            WHERE device_id = #{deviceId}
              AND alarm_type IN ('DEVICE_OFFLINE', 'DEVICE_FAULT')
              AND alarm_status IN ('PENDING', 'PROCESSING')
            """)
    int autoResolveDeviceStatusAlarms(@Param("deviceId") Long deviceId,
                                      @Param("note") String note,
                                      @Param("handledAt") LocalDateTime handledAt);
}
