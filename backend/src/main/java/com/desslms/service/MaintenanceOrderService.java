package com.desslms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.desslms.common.BusinessException;
import com.desslms.common.PageResult;
import com.desslms.dto.MaintenanceRecordRequest;
import com.desslms.dto.OrderAssignRequest;
import com.desslms.dto.OrderCreateRequest;
import com.desslms.dto.OrderStatusRequest;
import com.desslms.entity.AlarmRecord;
import com.desslms.entity.EnergyDevice;
import com.desslms.entity.MaintenanceOrder;
import com.desslms.entity.MaintenanceRecord;
import com.desslms.entity.SysUser;
import com.desslms.mapper.AlarmRecordMapper;
import com.desslms.mapper.MaintenanceOrderMapper;
import com.desslms.mapper.MaintenanceRecordMapper;
import com.desslms.mapper.UserMapper;
import com.desslms.mapper.UserRoleMapper;
import com.desslms.security.LoginUser;
import com.desslms.vo.MaintenanceOrderVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class MaintenanceOrderService {

    private static final DateTimeFormatter ORDER_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Map<String, Set<String>> ALLOWED_TRANSITIONS = Map.of(
            "PENDING", Set.of("PROCESSING", "CANCELLED"),
            "PROCESSING", Set.of("COMPLETED", "CANCELLED"),
            "COMPLETED", Set.of(),
            "CANCELLED", Set.of()
    );

    private final MaintenanceOrderMapper orderMapper;
    private final MaintenanceRecordMapper recordMapper;
    private final AlarmRecordMapper alarmRecordMapper;
    private final DeviceService deviceService;
    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final AlarmService alarmService;

    public MaintenanceOrderService(MaintenanceOrderMapper orderMapper, MaintenanceRecordMapper recordMapper,
                                   AlarmRecordMapper alarmRecordMapper, DeviceService deviceService,
                                   UserMapper userMapper, UserRoleMapper userRoleMapper, AlarmService alarmService) {
        this.orderMapper = orderMapper;
        this.recordMapper = recordMapper;
        this.alarmRecordMapper = alarmRecordMapper;
        this.deviceService = deviceService;
        this.userMapper = userMapper;
        this.userRoleMapper = userRoleMapper;
        this.alarmService = alarmService;
    }

    public PageResult<MaintenanceOrderVO> page(long pageNum, long pageSize, String keyword, String status,
                                               String priority, Long deviceId, Long assigneeId) {
        IPage<MaintenanceOrderVO> page = orderMapper.selectOrderPage(new Page<>(Math.max(1, pageNum),
                Math.min(100, Math.max(1, pageSize))), keyword, status, priority, deviceId, assigneeId);
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    public MaintenanceOrderVO detail(Long id) {
        MaintenanceOrderVO vo = orderMapper.selectOrderVoById(id);
        if (vo == null) {
            throw BusinessException.notFound("运维工单不存在");
        }
        return withRecords(vo);
    }

    @Transactional
    public MaintenanceOrderVO create(OrderCreateRequest request, LoginUser creator) {
        EnergyDevice device = deviceService.requireDevice(request.deviceId());
        if (request.alarmId() != null) {
            AlarmRecord alarm = alarmRecordMapper.selectById(request.alarmId());
            if (alarm == null) {
                throw BusinessException.badRequest("关联告警不存在");
            }
            if (!alarm.getDeviceId().equals(device.getId())) {
                throw BusinessException.badRequest("关联告警与工单设备不一致");
            }
        }
        if (request.assigneeId() != null) {
            validateAssignee(request.assigneeId());
            if (!creator.hasRole("ADMIN") && !request.assigneeId().equals(creator.userId())) {
                throw new BusinessException(403, "运维人员只能将工单分配给自己");
            }
        }

        MaintenanceOrder order = new MaintenanceOrder();
        order.setOrderNo(generateOrderNo());
        order.setDeviceId(request.deviceId());
        order.setAlarmId(request.alarmId());
        order.setTitle(request.title().trim());
        order.setDescription(request.description().trim());
        order.setStatus("PENDING");
        order.setPriority(request.priority());
        order.setAssigneeId(request.assigneeId());
        order.setCreatedBy(creator.userId());
        orderMapper.insert(order);

        addRecordInternal(order.getId(), creator.userId(), "CREATE",
                request.assigneeId() == null ? "创建运维工单" : "创建运维工单并分配处理人员");
        alarmService.markProcessing(request.alarmId());
        return detail(order.getId());
    }

    @Transactional
    public MaintenanceOrderVO assign(Long id, OrderAssignRequest request, LoginUser operator) {
        MaintenanceOrder snapshot = requireOrder(id);
        if (isTerminal(snapshot.getStatus())) {
            throw BusinessException.conflict("已完成或已取消的工单不能重新分配");
        }
        SysUser assignee = validateAssignee(request.assigneeId());
        if (!operator.hasRole("ADMIN")) {
            if (!request.assigneeId().equals(operator.userId())) {
                throw new BusinessException(403, "运维人员只能领取未分配工单给本人");
            }
            int updated = orderMapper.claimIfUnassigned(id, operator.userId());
            if (updated == 0) {
                MaintenanceOrder latest = requireOrder(id);
                if (isTerminal(latest.getStatus())) {
                    throw BusinessException.conflict("已完成或已取消的工单不能领取");
                }
                throw BusinessException.conflict("工单已被其他运维人员领取或分配，请刷新后重试");
            }
            addRecordInternal(id, operator.userId(), "CLAIM", "领取未分配工单");
            return detail(id);
        }
        int updated = orderMapper.assignIfActive(id, request.assigneeId());
        if (updated == 0) {
            MaintenanceOrder latest = requireOrder(id);
            if (isTerminal(latest.getStatus())) {
                throw BusinessException.conflict("已完成或已取消的工单不能再分配");
            }
            throw BusinessException.conflict("工单状态已变化，请刷新后重试");
        }
        addRecordInternal(id, operator.userId(), "ASSIGN", "工单分配给 " + assignee.getRealName());
        return detail(id);
    }

    @Transactional
    public MaintenanceOrderVO updateStatus(Long id, OrderStatusRequest request, LoginUser operator) {
        MaintenanceOrder order = requireOrder(id);
        assertCanOperate(order, operator);
        String target = request.status();
        if (target.equals(order.getStatus())) {
            return detail(id);
        }
        String expectedStatus = order.getStatus();
        Set<String> allowed = ALLOWED_TRANSITIONS.getOrDefault(expectedStatus, Set.of());
        if (!allowed.contains(target)) {
            throw BusinessException.badRequest("工单状态不能从 " + expectedStatus + " 变更为 " + target);
        }
        LocalDateTime completedAt = "COMPLETED".equals(target) ? LocalDateTime.now() : null;
        int updated = operator.hasRole("ADMIN")
                ? orderMapper.updateStatusAsAdmin(id, expectedStatus, target, completedAt)
                : orderMapper.updateStatusAsAssignee(id, expectedStatus, target, completedAt, operator.userId());
        if (updated == 0) {
            throw BusinessException.conflict("工单状态或处理人已发生变化，请刷新后重试");
        }
        String content = request.note() == null || request.note().isBlank()
                ? "工单状态更新为 " + target
                : request.note().trim();
        addRecordInternal(id, operator.userId(), target, content);
        if ("COMPLETED".equals(target)) {
            alarmService.resolveLinkedAlarm(order.getAlarmId(), operator.userId(), content);
        }
        return detail(id);
    }

    @Transactional
    public MaintenanceOrderVO addRecord(Long id, MaintenanceRecordRequest request, LoginUser operator) {
        MaintenanceOrder order = orderMapper.selectByIdForUpdate(id);
        if (order == null) {
            throw BusinessException.notFound("运维工单不存在");
        }
        assertCanOperate(order, operator);
        if (isTerminal(order.getStatus())) {
            throw BusinessException.conflict("已完成或已取消的工单不能追加处理记录");
        }
        addRecordInternal(id, operator.userId(), request.actionType().trim().toUpperCase(), request.content().trim());
        return detail(id);
    }

    private MaintenanceOrder requireOrder(Long id) {
        MaintenanceOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw BusinessException.notFound("运维工单不存在");
        }
        return order;
    }

    private SysUser validateAssignee(Long assigneeId) {
        SysUser user = userMapper.selectById(assigneeId);
        if (user == null || !"ENABLED".equals(user.getStatus())) {
            throw BusinessException.badRequest("运维人员不存在或已被禁用");
        }
        List<String> roles = userRoleMapper.selectRoleCodesByUserId(assigneeId);
        if (!roles.contains("OPERATOR")) {
            throw BusinessException.badRequest("工单处理人仅允许启用状态的运维人员");
        }
        return user;
    }

    private void assertCanOperate(MaintenanceOrder order, LoginUser operator) {
        if (operator.hasRole("ADMIN")) {
            return;
        }
        if (order.getAssigneeId() == null) {
            throw new BusinessException(403, "请先领取工单后再处理");
        }
        if (order.getAssigneeId().equals(operator.userId())) {
            return;
        }
        throw new BusinessException(403, "只能处理分配给自己的运维工单");
    }

    private void addRecordInternal(Long orderId, Long operatorId, String actionType, String content) {
        MaintenanceRecord record = new MaintenanceRecord();
        record.setOrderId(orderId);
        record.setOperatorId(operatorId);
        record.setActionType(actionType);
        record.setContent(content);
        recordMapper.insert(record);
    }

    private MaintenanceOrderVO withRecords(MaintenanceOrderVO vo) {
        vo.setRecords(recordMapper.selectByOrderId(vo.getId()));
        return vo;
    }

    private boolean isTerminal(String status) {
        return "COMPLETED".equals(status) || "CANCELLED".equals(status);
    }

    private String generateOrderNo() {
        return "WO" + LocalDateTime.now().format(ORDER_TIME)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
