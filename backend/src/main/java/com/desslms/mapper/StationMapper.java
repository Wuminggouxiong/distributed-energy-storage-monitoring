package com.desslms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.desslms.entity.Station;
import com.desslms.vo.DashboardOverviewVO;
import com.desslms.vo.StationVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface StationMapper extends BaseMapper<Station> {

    @Select("""
            <script>
            SELECT s.id, s.station_name, s.station_code, s.region, s.address,
                   s.installed_capacity_mw, s.commission_date, s.status,
                   s.created_at, s.updated_at,
                   (SELECT COUNT(*) FROM energy_device d WHERE d.station_id = s.id AND d.deleted = 0) AS device_count,
                   (SELECT COUNT(*) FROM energy_device d WHERE d.station_id = s.id AND d.deleted = 0 AND d.status = 'ONLINE') AS online_device_count
            FROM station s
            WHERE s.deleted = 0
            <if test="keyword != null and keyword != ''">
                AND (s.station_name LIKE CONCAT('%', #{keyword}, '%') OR s.station_code LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            <if test="region != null and region != ''">
                AND s.region = #{region}
            </if>
            <if test="status != null and status != ''">
                AND s.status = #{status}
            </if>
            ORDER BY s.created_at DESC, s.id DESC
            </script>
            """)
    IPage<StationVO> selectStationPage(Page<StationVO> page,
                                       @Param("keyword") String keyword,
                                       @Param("region") String region,
                                       @Param("status") String status);

    @Select("""
            SELECT s.id, s.station_name, s.station_code, s.region, s.address,
                   s.installed_capacity_mw, s.commission_date, s.status,
                   s.created_at, s.updated_at,
                   (SELECT COUNT(*) FROM energy_device d WHERE d.station_id = s.id AND d.deleted = 0) AS device_count,
                   (SELECT COUNT(*) FROM energy_device d WHERE d.station_id = s.id AND d.deleted = 0 AND d.status = 'ONLINE') AS online_device_count
            FROM station s
            WHERE s.id = #{id} AND s.deleted = 0
            """)
    StationVO selectStationVoById(@Param("id") Long id);

    @Select("SELECT status, COUNT(*) AS count FROM station WHERE deleted = 0 GROUP BY status ORDER BY status")
    List<DashboardOverviewVO.StationStatusItem> selectStatusDistribution();
}
