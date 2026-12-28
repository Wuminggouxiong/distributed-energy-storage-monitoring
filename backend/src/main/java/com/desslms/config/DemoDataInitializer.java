package com.desslms.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.desslms.algorithm.RulPredictor;
import com.desslms.algorithm.SohCalculator;
import com.desslms.dto.DeviceSaveRequest;
import com.desslms.dto.OrderCreateRequest;
import com.desslms.dto.OrderStatusRequest;
import com.desslms.dto.StationSaveRequest;
import com.desslms.entity.AlarmRecord;
import com.desslms.entity.BatteryAssessment;
import com.desslms.entity.BatteryData;
import com.desslms.entity.SysUser;
import com.desslms.mapper.AlarmRecordMapper;
import com.desslms.mapper.AssessmentMapper;
import com.desslms.mapper.BatteryDataMapper;
import com.desslms.mapper.StationMapper;
import com.desslms.mapper.UserMapper;
import com.desslms.security.LoginUser;
import com.desslms.service.AlarmService;
import com.desslms.service.DeviceService;
import com.desslms.service.MaintenanceOrderService;
import com.desslms.service.StationService;
import com.desslms.vo.DeviceVO;
import com.desslms.vo.MaintenanceOrderVO;
import com.desslms.vo.StationVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 首次启动且业务库为空时写入演示电站、设备、历史监测数据、评估记录和工单。
 * 所有数据均为模拟数据，用于课程演示和前后端联调。
 */
@Component
@Order(10)
@ConditionalOnProperty(prefix = "app.demo-data", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);
    private static final BigDecimal DEGRADE_RATE = new BigDecimal("0.008");

    private final StationMapper stationMapper;
    private final UserMapper userMapper;
    private final BatteryDataMapper batteryDataMapper;
    private final AssessmentMapper assessmentMapper;
    private final AlarmRecordMapper alarmRecordMapper;
    private final StationService stationService;
    private final DeviceService deviceService;
    private final AlarmService alarmService;
    private final MaintenanceOrderService orderService;
    private final SohCalculator sohCalculator;
    private final RulPredictor rulPredictor;

    public DemoDataInitializer(StationMapper stationMapper, UserMapper userMapper,
                               BatteryDataMapper batteryDataMapper, AssessmentMapper assessmentMapper,
                               AlarmRecordMapper alarmRecordMapper, StationService stationService,
                               DeviceService deviceService, AlarmService alarmService,
                               MaintenanceOrderService orderService, SohCalculator sohCalculator,
                               RulPredictor rulPredictor) {
        this.stationMapper = stationMapper;
        this.userMapper = userMapper;
        this.batteryDataMapper = batteryDataMapper;
        this.assessmentMapper = assessmentMapper;
        this.alarmRecordMapper = alarmRecordMapper;
        this.stationService = stationService;
        this.deviceService = deviceService;
        this.alarmService = alarmService;
        this.orderService = orderService;
        this.sohCalculator = sohCalculator;
        this.rulPredictor = rulPredictor;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (stationMapper.selectCount(null) > 0) {
            return;
        }
        log.info("业务库为空，开始初始化第一阶段演示数据");
        SysUser admin = requireUser("admin");
        SysUser operator = requireUser("operator");

        StationVO station1 = stationService.create(new StationSaveRequest(
                "华东滨江储能站", "HD-BJ-001", "华东",
                "江苏省南京市江宁区滨江开发区能源路18号", new BigDecimal("120.00"),
                LocalDate.of(2024, 3, 15), "RUNNING"));
        StationVO station2 = stationService.create(new StationSaveRequest(
                "临港工业园储能站", "LG-GY-002", "华东",
                "上海市浦东新区临港新片区海港大道66号", new BigDecimal("80.00"),
                LocalDate.of(2024, 9, 1), "RUNNING"));
        StationVO station3 = stationService.create(new StationSaveRequest(
                "西北风光配储站", "XB-FG-003", "西北",
                "甘肃省酒泉市肃州区新能源产业园", new BigDecimal("200.00"),
                LocalDate.of(2025, 4, 20), "MAINTENANCE"));

        DeviceVO bat1 = deviceService.create(battery(station1.id(), "HD-BAT-001", "滨江1号电池舱", "CATL-280Ah",
                "280.00", "2024-03-20", "ONLINE"));
        DeviceVO bat2 = deviceService.create(battery(station1.id(), "HD-BAT-002", "滨江2号电池舱", "CATL-280Ah",
                "280.00", "2024-03-20", "ONLINE"));
        deviceService.create(new DeviceSaveRequest(station1.id(), "HD-BMS-001", "滨江电池管理主机", "BMS",
                "BMS-3000", null, LocalDate.of(2024, 3, 20), "ONLINE"));
        deviceService.create(new DeviceSaveRequest(station1.id(), "HD-PCS-001", "滨江1号变流器", "PCS",
                "PCS-500K", new BigDecimal("500.00"), LocalDate.of(2024, 3, 18), "ONLINE"));

        DeviceVO bat3 = deviceService.create(battery(station2.id(), "LG-BAT-003", "临港3号电池舱", "EVE-280Ah",
                "280.00", "2024-09-05", "ONLINE"));
        DeviceVO bat4 = deviceService.create(battery(station2.id(), "LG-BAT-004", "临港4号电池舱", "EVE-280Ah",
                "280.00", "2024-09-05", "FAULT"));
        deviceService.create(new DeviceSaveRequest(station2.id(), "LG-PCS-002", "临港2号变流器", "PCS",
                "PCS-630K", new BigDecimal("630.00"), LocalDate.of(2024, 9, 3), "ONLINE"));

        DeviceVO bat5 = deviceService.create(battery(station3.id(), "XB-BAT-005", "西北5号电池舱", "REPT-314Ah",
                "314.00", "2025-04-25", "ONLINE"));
        DeviceVO bat6 = deviceService.create(battery(station3.id(), "XB-BAT-006", "西北6号电池舱", "REPT-314Ah",
                "314.00", "2025-04-25", "OFFLINE"));
        deviceService.create(new DeviceSaveRequest(station3.id(), "XB-BMS-002", "西北电池管理主机", "BMS",
                "BMS-4000", null, LocalDate.of(2025, 4, 25), "ONLINE"));

        seedBattery(bat1, new BigDecimal("720"), 0);
        seedBattery(bat2, new BigDecimal("930"), 0);
        seedBattery(bat3, new BigDecimal("1180"), 0);
        seedBattery(bat4, new BigDecimal("1360"), 4);
        seedBattery(bat5, new BigDecimal("260"), 0);
        seedBattery(bat6, new BigDecimal("1620"), 8);

        LocalDateTime now = LocalDateTime.now();
        AlarmRecord tempAlarm = alarmService.raiseOrUpdate(bat2.getId(), "HIGH_TEMPERATURE", "WARNING",
                "电池温度超过预警阈值", new BigDecimal("45.0"), new BigDecimal("48.20"), now.minusMinutes(18));
        AlarmRecord faultAlarm = alarmRecordMapper.selectOpenForUpdate(bat4.getId(), "DEVICE_FAULT");
        AlarmRecord offlineAlarm = alarmRecordMapper.selectOpenForUpdate(bat6.getId(), "DEVICE_OFFLINE");

        LoginUser adminPrincipal = new LoginUser(admin.getId(), admin.getUsername(), List.of("ADMIN"));
        LoginUser operatorPrincipal = new LoginUser(operator.getId(), operator.getUsername(), List.of("OPERATOR"));
        MaintenanceOrderVO firstOrder = orderService.create(new OrderCreateRequest(
                bat2.getId(), tempAlarm.getId(), "2号电池舱温升异常排查",
                "巡检发现电池舱温度持续高于预警阈值，请检查散热风道、环境温度与充放电倍率。",
                "HIGH", operator.getId()), adminPrincipal);
        orderService.updateStatus(firstOrder.getId(),
                new OrderStatusRequest("PROCESSING", "已到达现场，开始检查散热系统与温度采样回路。"),
                operatorPrincipal);
        if (faultAlarm != null) {
            orderService.create(new OrderCreateRequest(
                    bat4.getId(), faultAlarm.getId(), "4号电池舱故障检修",
                    "设备处于故障状态，模拟 BMS 上报绝缘告警，请安排停电检查并记录维修结果。",
                    "URGENT", null), adminPrincipal);
        }
        if (offlineAlarm != null) {
            orderService.create(new OrderCreateRequest(
                    bat6.getId(), offlineAlarm.getId(), "6号电池舱通信中断恢复",
                    "设备离线且无新增运行数据，请检查通信网关与站内网络链路。",
                    "MEDIUM", operator.getId()), adminPrincipal);
        }
        log.info("演示数据初始化完成：3 座电站、10 台设备、{} 条历史监测数据", 6 * 48);
    }

    private DeviceSaveRequest battery(Long stationId, String code, String name, String model,
                                      String ratedCapacity, String commissionedAt, String status) {
        return new DeviceSaveRequest(stationId, code, name, "BATTERY", model,
                new BigDecimal(ratedCapacity), LocalDate.parse(commissionedAt), status);
    }

    private void seedBattery(DeviceVO device, BigDecimal baseCycle, int historyEndHoursAgo) {
        BigDecimal rated = device.getRatedCapacity();
        LocalDateTime end = LocalDateTime.now().minusHours(historyEndHoursAgo);
        LocalDateTime start = end.minusHours(24);
        int count = 48;
        double deviceSeed = device.getId() == null ? 1 : device.getId();

        for (int i = 0; i < count; i++) {
            double progress = i / (double) (count - 1);
            double cycle = baseCycle.doubleValue() - (1 - progress) * 3.6;
            double phase = i * 0.27 + deviceSeed * 0.55;
            double soc = 58.0 + 24.0 * Math.sin(phase);
            double current = -108.0 * Math.cos(phase);
            double temperature = 29.0 + Math.abs(current) * 0.07 + 1.5 * Math.sin(i * 0.21 + deviceSeed);
            double voltage = 51.2 + (soc - 50.0) * 0.065 - current * 0.006 + 0.05 * Math.sin(i * 0.4);
            double actualCapacity = rated.doubleValue() * (100.0 - cycle * 0.008) / 100.0;
            double soh = actualCapacity / rated.doubleValue() * 100.0 + 0.025 * Math.sin(i * 0.7 + deviceSeed);

            BatteryData data = new BatteryData();
            data.setDeviceId(device.getId());
            data.setVoltage(decimal(voltage, 3));
            data.setCurrentValue(decimal(current, 3));
            data.setTemperature(decimal(temperature, 3));
            data.setSoc(decimal(soc, 3));
            data.setSoh(decimal(soh, 3));
            data.setPower(decimal(Math.abs(voltage * current) / 1000.0, 3));
            data.setCycleCount(decimal(cycle, 3));
            data.setCollectTime(start.plusMinutes(i * 30L));
            batteryDataMapper.insert(data);
        }

        List<RulPredictor.SohPoint> points = new ArrayList<>();
        int assessmentCount = 7;
        for (int i = 0; i < assessmentCount; i++) {
            BigDecimal cycle = baseCycle.subtract(BigDecimal.valueOf((assessmentCount - 1L - i) * 6L));
            BigDecimal actual = rated.multiply(BigDecimal.valueOf(100).subtract(cycle.multiply(DEGRADE_RATE)))
                    .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            BigDecimal soh = sohCalculator.calculate(actual, rated);
            points.add(new RulPredictor.SohPoint(cycle, soh));
            RulPredictor.Prediction prediction = rulPredictor.predict(points, cycle, soh);
            LocalDateTime assessedAt = LocalDateTime.now().minusDays(30L - i * 5L).minusMinutes(5);

            BatteryAssessment assessment = new BatteryAssessment();
            assessment.setDeviceId(device.getId());
            assessment.setRatedCapacityAh(rated);
            assessment.setActualCapacityAh(actual);
            assessment.setSoh(soh);
            assessment.setCycleCount(cycle);
            assessment.setModelName("容量法SOH + 循环次数线性回归（演示）");
            assessment.setFittedIntercept(prediction.intercept());
            assessment.setFittedSlope(prediction.slope());
            assessment.setFitRSquared(prediction.rSquared());
            assessment.setPredictedEndCycle(prediction.predictedEndCycle());
            assessment.setRulCycles(prediction.rulCycles());
            assessment.setRulDays(prediction.rulCycles() == null ? null
                    : prediction.rulCycles().divide(new BigDecimal("1.20"), 2, RoundingMode.HALF_UP));
            assessment.setPredictionStatus(prediction.status());
            assessment.setNote(prediction.note());
            assessment.setAssessedAt(assessedAt);
            assessmentMapper.insert(assessment);
        }
    }

    private SysUser requireUser(String username) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username).last("LIMIT 1"));
        if (user == null) {
            throw new IllegalStateException("缺少默认账号：" + username + "，请检查 sql/data.sql");
        }
        return user;
    }

    private BigDecimal decimal(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
    }
}
