package com.desslms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.desslms.common.BusinessException;
import com.desslms.common.PageResult;
import com.desslms.dto.StationSaveRequest;
import com.desslms.entity.Station;
import com.desslms.mapper.DeviceMapper;
import com.desslms.mapper.StationMapper;
import com.desslms.vo.DeviceVO;
import com.desslms.vo.StationVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StationService {

    private final StationMapper stationMapper;
    private final DeviceMapper deviceMapper;
    private final DeviceService deviceService;

    public StationService(StationMapper stationMapper, DeviceMapper deviceMapper, DeviceService deviceService) {
        this.stationMapper = stationMapper;
        this.deviceMapper = deviceMapper;
        this.deviceService = deviceService;
    }

    public PageResult<StationVO> page(long pageNum, long pageSize, String keyword, String region, String status) {
        IPage<StationVO> page = stationMapper.selectStationPage(new Page<>(pageNum, pageSize), keyword, region, status);
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    public StationVO detail(Long id) {
        StationVO vo = stationMapper.selectStationVoById(id);
        if (vo == null) {
            throw BusinessException.notFound("电站不存在");
        }
        return vo;
    }

    public List<DeviceVO> devices(Long stationId) {
        detail(stationId);
        return deviceService.listAll(stationId, null);
    }

    @Transactional
    public StationVO create(StationSaveRequest request) {
        Station station = new Station();
        copy(request, station);
        stationMapper.insert(station);
        return detail(station.getId());
    }

    @Transactional
    public StationVO update(Long id, StationSaveRequest request) {
        Station station = stationMapper.selectById(id);
        if (station == null) {
            throw BusinessException.notFound("电站不存在");
        }
        copy(request, station);
        stationMapper.updateById(station);
        return detail(id);
    }

    @Transactional
    public void delete(Long id) {
        detail(id);
        long count = deviceMapper.selectCount(new LambdaQueryWrapper<com.desslms.entity.EnergyDevice>()
                .eq(com.desslms.entity.EnergyDevice::getStationId, id));
        if (count > 0) {
            throw BusinessException.conflict("该电站下仍有设备档案，不能删除");
        }
        stationMapper.deleteById(id);
    }

    private void copy(StationSaveRequest request, Station station) {
        station.setStationName(request.stationName().trim());
        station.setStationCode(request.stationCode().trim());
        station.setRegion(request.region().trim());
        station.setAddress(request.address().trim());
        station.setInstalledCapacityMw(request.installedCapacityMw());
        station.setCommissionDate(request.commissionDate());
        station.setStatus(request.status());
    }
}
