package com.desslms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.desslms.algorithm.RulPredictor;
import com.desslms.algorithm.SohCalculator;
import com.desslms.common.BusinessException;
import com.desslms.common.PageResult;
import com.desslms.entity.BatteryAssessment;
import com.desslms.entity.BatteryData;
import com.desslms.entity.EnergyDevice;
import com.desslms.mapper.AssessmentMapper;
import com.desslms.mapper.BatteryDataMapper;
import com.desslms.mapper.DeviceMapper;
import com.desslms.simulation.SimulationDataCollector;
import com.desslms.vo.AssessmentReportVO;
import com.desslms.vo.AssessmentVO;
import com.desslms.vo.DeviceVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AssessmentService {

    private static final String MODEL_NAME = "容量法SOH + 循环次数线性回归（演示）";
    private static final String MODEL_DESCRIPTION =
            "SOH 按“实际可用容量 / 额定容量 × 100%”计算；RUL 使用历史 SOH 对累计循环次数的简化线性回归估算，" +
                    "以 SOH=80% 作为演示寿命终点。该结果是估算值，不是工业级电池寿命预测结论。";

    private final AssessmentMapper assessmentMapper;
    private final DeviceMapper deviceMapper;
    private final BatteryDataMapper batteryDataMapper;
    private final SohCalculator sohCalculator;
    private final RulPredictor rulPredictor;
    private final SimulationDataCollector dataCollector;
    private final DeviceService deviceService;

    public AssessmentService(AssessmentMapper assessmentMapper, DeviceMapper deviceMapper,
                             BatteryDataMapper batteryDataMapper, SohCalculator sohCalculator,
                             RulPredictor rulPredictor, SimulationDataCollector dataCollector,
                             DeviceService deviceService) {
        this.assessmentMapper = assessmentMapper;
        this.deviceMapper = deviceMapper;
        this.batteryDataMapper = batteryDataMapper;
        this.sohCalculator = sohCalculator;
        this.rulPredictor = rulPredictor;
        this.dataCollector = dataCollector;
        this.deviceService = deviceService;
    }

    @Transactional
    public AssessmentReportVO evaluate(Long deviceId) {
        EnergyDevice device = requireBatteryDevice(deviceId);
        BatteryData latestData = batteryDataMapper.selectLatestByDeviceId(deviceId);
        if (latestData == null) {
            throw BusinessException.badRequest("该设备尚无运行数据，请先启动模拟采集");
        }
        BigDecimal cycleCount = latestData.getCycleCount();
        BigDecimal ratedCapacity = device.getRatedCapacity();
        BigDecimal actualCapacity = dataCollector.measureActualCapacity(device, cycleCount);
        BigDecimal soh = sohCalculator.calculate(actualCapacity, ratedCapacity);

        List<BatteryAssessment> history = assessmentMapper.selectAllByDeviceId(deviceId);
        BigDecimal averageDailyCycles = estimateDailyCycles(history);
        List<RulPredictor.SohPoint> points = new ArrayList<>();
        for (BatteryAssessment item : history) {
            points.add(new RulPredictor.SohPoint(item.getCycleCount(), item.getSoh()));
        }
        points.add(new RulPredictor.SohPoint(cycleCount, soh));

        RulPredictor.Prediction prediction = rulPredictor.predict(points, cycleCount, soh);
        BigDecimal rulDays = calculateRulDays(prediction, averageDailyCycles);

        BatteryAssessment assessment = new BatteryAssessment();
        assessment.setDeviceId(deviceId);
        assessment.setRatedCapacityAh(ratedCapacity);
        assessment.setActualCapacityAh(actualCapacity);
        assessment.setSoh(soh);
        assessment.setCycleCount(cycleCount);
        assessment.setModelName(MODEL_NAME);
        assessment.setFittedIntercept(prediction.intercept());
        assessment.setFittedSlope(prediction.slope());
        assessment.setFitRSquared(prediction.rSquared());
        assessment.setPredictedEndCycle(prediction.predictedEndCycle());
        assessment.setRulCycles(prediction.rulCycles());
        assessment.setRulDays(rulDays);
        assessment.setPredictionStatus(prediction.status());
        assessment.setNote(prediction.note());
        assessment.setAssessedAt(LocalDateTime.now());
        assessmentMapper.insert(assessment);
        return buildReport(deviceService.detail(deviceId), assessmentMapper.selectAllByDeviceId(deviceId), assessment);
    }

    public PageResult<AssessmentVO> page(long pageNum, long pageSize, Long deviceId) {
        IPage<AssessmentVO> page = assessmentMapper.selectAssessmentPage(new Page<>(pageNum, pageSize), deviceId);
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    public AssessmentReportVO report(Long deviceId) {
        requireBatteryDevice(deviceId);
        DeviceVO device = deviceService.detail(deviceId);
        List<BatteryAssessment> history = assessmentMapper.selectAllByDeviceId(deviceId);
        BatteryAssessment latest = history.isEmpty() ? null : history.get(history.size() - 1);
        return buildReport(device, history, latest);
    }

    private AssessmentReportVO buildReport(DeviceVO device, List<BatteryAssessment> history, BatteryAssessment latest) {
        List<AssessmentVO> historyVo = history.stream().map(this::toVo).toList();
        if (latest == null) {
            return new AssessmentReportVO(device, null, null, device.getRatedCapacity(), null,
                    historyVo, null, null, null, null, "NO_ASSESSMENT", MODEL_NAME, MODEL_DESCRIPTION, true, null);
        }
        BigDecimal averageDailyCycles = estimateDailyCycles(history);
        return new AssessmentReportVO(
                device,
                latest.getSoh(),
                latest.getActualCapacityAh(),
                latest.getRatedCapacityAh(),
                latest.getCycleCount(),
                historyVo,
                latest.getPredictedEndCycle(),
                latest.getRulCycles(),
                latest.getRulDays(),
                averageDailyCycles,
                latest.getPredictionStatus(),
                MODEL_NAME,
                MODEL_DESCRIPTION,
                true,
                latest.getAssessedAt()
        );
    }

    private EnergyDevice requireBatteryDevice(Long deviceId) {
        EnergyDevice device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw BusinessException.notFound("设备不存在");
        }
        if (!"BATTERY".equals(device.getDeviceType())) {
            throw BusinessException.badRequest("只有电池组设备支持健康度与寿命评估");
        }
        if (device.getRatedCapacity() == null || device.getRatedCapacity().compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.badRequest("电池组未配置有效的额定容量");
        }
        return device;
    }

    private BigDecimal estimateDailyCycles(List<BatteryAssessment> history) {
        if (history.size() < 2) {
            return new BigDecimal("1.00");
        }
        BatteryAssessment first = history.get(0);
        BatteryAssessment last = history.get(history.size() - 1);
        long minutes = Duration.between(first.getAssessedAt(), last.getAssessedAt()).toMinutes();
        BigDecimal deltaCycles = last.getCycleCount().subtract(first.getCycleCount());
        if (minutes < 360 || deltaCycles.compareTo(BigDecimal.ZERO) <= 0) {
            return new BigDecimal("1.00");
        }
        double days = minutes / 1440.0;
        return deltaCycles.divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateRulDays(RulPredictor.Prediction prediction, BigDecimal averageDailyCycles) {
        if (prediction.rulCycles() == null) {
            return null;
        }
        if ("REACHED_END_OF_LIFE".equals(prediction.status())) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return prediction.rulCycles().divide(averageDailyCycles, 2, RoundingMode.HALF_UP);
    }

    private AssessmentVO toVo(BatteryAssessment item) {
        return new AssessmentVO(item.getId(), item.getDeviceId(), item.getRatedCapacityAh(),
                item.getActualCapacityAh(), item.getSoh(), item.getCycleCount(), item.getModelName(),
                item.getFittedIntercept(), item.getFittedSlope(), item.getFitRSquared(),
                item.getPredictedEndCycle(), item.getRulCycles(), item.getRulDays(),
                item.getPredictionStatus(), item.getNote(), item.getAssessedAt());
    }
}
