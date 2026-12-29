# 分布式储能电站运行监测与寿命评估管理系统

> 以电站与设备管理为基础，以运行数据监测为核心，以电池寿命评估为特色。

**dess-lms** 是一个基于 Vue 3、Spring Boot 和 MySQL 的前后端分离管理系统。项目围绕储能电站日常运维场景，将设备档案、运行监测、异常告警、运维工单和 SOH/RUL 评估整合为一套可运行、可验证的业务闭环。

> **当前版本边界：** 不接入真实储能硬件。运行数据与容量测量值由模拟采集器生成并写入 MySQL；采集接口为后续 MQTT、Modbus 接入预留扩展空间。SOH/RUL 模型用于演示，不代表工业级电池寿命预测结论。

## 项目概览

| 维度 | 当前实现 |
| --- | --- |
| 业务视图 | 10 个：登录、运行总览、电站、设备、实时监测、历史数据、告警、寿命评估、运维工单、用户与权限 |
| 权限模型 | `ADMIN`、`OPERATOR`、`MANAGER` 三类角色，共 4 个演示账号 |
| 核心模块 | 认证授权、档案管理、模拟采集、运行监测、告警、运维工单、SOH/RUL 评估、运行总览 |
| 自动化验证 | 16 个后端测试 + 20 个前端 Node 测试 |
| 技术形态 | Spring Boot 单体后端 + Vue 3 SPA + MySQL，前后端通过 REST API 解耦 |

---

## 系统展示

建议按以下顺序展示真实页面截图：

1. 运行总览：设备可用性、告警摘要、监测 SOH、健康度排名与趋势；
2. 实时监测：模拟控制、异常注入、最新采样与指标曲线；
3. 告警管理：告警去重结果、处理抽屉与工单联动；
4. 寿命评估：容量法 SOH、历史衰减曲线、回归拟合与 RUL 状态。

<!-- 将真实页面截图放入 docs/screenshots/ 后，可在此添加 Markdown 图片：
![运行总览](docs/screenshots/dashboard.png)
![实时监测](docs/screenshots/monitoring.png)
![告警管理](docs/screenshots/alarms.png)
![寿命评估](docs/screenshots/assessment.png)
-->

---

## 核心功能

| 模块 | 主要能力 |
| --- | --- |
| 认证与权限 | JWT 登录、退出登录、个人资料与密码修改；用户、角色、启用/禁用及管理员重置密码；统一 `401`/`403` 响应 |
| 电站与设备 | 电站及 `BATTERY`/`BMS`/`PCS` 设备档案筛选、分页、增删改查；逻辑删除与关联约束 |
| 运行监测 | 在线电池组周期采集；最新值、历史区间、趋势与原始采样查询；采集启停、立即采集和异常注入 |
| 异常告警 | 温度、电压、SOC、SOH 和设备状态告警；重复异常合并、等级升级、人工处理及工单联动 |
| 运维工单 | 创建、分配/领取、状态流转、处理记录时间线、并发领取保护及告警联动 |
| 寿命评估 | 容量法 SOH、历史评估快照、衰减曲线、线性回归 RUL 估算及模型状态说明 |
| 运行总览 | 电站/设备/在线/故障统计、待处理告警、平均监测 SOH、状态分布、健康度排名与趋势 |

### 业务闭环

```text
电站与设备档案 → 模拟采集 → 实时监测 / 历史数据
                         │
                         ▼
                      异常告警
                         │
                         ▼
                  运维工单与维修记录
                         │
                         ▼
                    完成并关闭告警

运行数据与容量测量 → SOH 评估 → RUL 趋势估算 → 运行总览
```

## 工程亮点

| 技术问题 | 实现方案 | 关键位置 |
| --- | --- | --- |
| 无状态认证与权限隔离 | Spring Security + JWT 过滤器 + `@PreAuthorize` + Service 归属校验 | `security/`、`controller/`、`service/` |
| 工单并发领取 | 数据库条件更新校验 `assignee_id IS NULL AND status='PENDING'`，受影响行数为 0 时返回冲突 | `MaintenanceOrderMapper` |
| 状态流转一致性 | 事务 + 预期状态条件更新；管理员与处理人使用不同 SQL 约束 | `MaintenanceOrderService` |
| 告警重复触发 | `FOR UPDATE` 查询未关闭告警，合并触发次数并只升不降地更新等级 | `AlarmRecordMapper`、`AlarmService` |
| 采集实现可替换 | `SimulationDataCollector` 隔离采集与容量测量能力 | `simulation/`、`AssessmentService` |
| 前端异步一致性 | 请求序号隔离过期响应；详情抽屉单独处理切换、失败和重试 | `useQueryState`、`useDetailDrawer` |
| 时序数据可读性 | 采样缺口识别、趋势判定、ECharts LTTB 降采样与无障碍摘要 | `metrics.js`、`LineChart.vue` |
| 评估口径可追溯 | 区分监测 SOH 与容量法 SOH；每次评估保存参数、拟合指标和模型状态 | `SohCalculator`、`RulPredictor`、`battery_assessment` |

---

## 技术架构

### 技术栈

| 层次 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot 3.3.5、Spring MVC、Spring Validation、Spring Security 6 |
| 认证与数据访问 | JWT（JJWT 0.12.6）、MyBatis-Plus 3.5.7、Maven Wrapper |
| 数据库 | MySQL 8.x，InnoDB、utf8mb4、外键与组合索引 |
| 前端 | Vue 3.5、Vite 8、Element Plus 2.8、Vue Router 4、Axios |
| 可视化与样式 | ECharts 6、自定义设计令牌、Manrope / Barlow Semi Condensed / IBM Plex Mono |
| 测试与构建 | JUnit 5、Spring Boot Test、MockMvc、MySQL 集成测试、Node 内置测试运行器、npm |

### 架构总览

```text
Vue 3 SPA
  ├─ Router guards / reactive auth store
  ├─ Axios interceptors（JWT、统一解包、401 处理）
  └─ Views / composables / ECharts
               │ HTTP / JSON（/api）
               ▼
Spring Security Filter Chain
  ├─ JWT 解析与进程内退出黑名单
  ├─ 无状态 SecurityContext
  └─ 统一 401 / 403 JSON
               ▼
Controller（参数校验、权限注解）
               ▼
Service（业务编排、事务、状态约束）
  ├─ SimulationScheduler → MonitoringService
  │                          ├─ SimulationDataCollector
  │                          ├─ AlarmService
  │                          └─ AssessmentService
  ├─ SohCalculator / RulPredictor
  └─ Mapper（MyBatis-Plus + 条件 SQL）
               ▼
             MySQL
```

后端采用经典分层结构，并保持以下职责边界：

- **Controller**：HTTP 参数绑定、Bean Validation、角色入口控制与统一响应；
- **Service**：业务规则、事务边界、状态流转、归属校验与跨模块编排；
- **Mapper**：分页联表查询、统计聚合、行锁与条件更新；
- **DTO / VO / Entity**：请求、展示与持久化模型分离；
- **Algorithm**：SOH 计算与 RUL 回归保持独立、可单测；
- **Simulation**：状态生成、采集调度、运行开关与业务编排解耦。

---

## 技术实现详解

### 1. 认证、授权与统一接口

认证链路采用无状态 JWT：

1. 登录成功后签发包含用户 ID、用户名和角色列表的 Token；
2. `JwtAuthenticationFilter` 解析 `Authorization: Bearer <token>`，将角色转换为 `ROLE_*` 权限并写入 `SecurityContext`；
3. Controller 使用 `@PreAuthorize` 控制角色入口，Service 再校验工单归属等资源级权限；
4. `RestAuthenticationEntryPoint` 与 `RestAccessDeniedHandler` 返回统一 JSON 结构；
5. 退出登录将 Token 写入当前进程黑名单，重启后清空，生产环境应迁移到 Redis。

权限控制不是只依赖前端隐藏按钮：路由守卫负责交互体验，后端接口与 Service 校验才是最终权限边界。`MANAGER` 可读取业务数据但不可执行写操作；`ADMIN` 保留全部业务管理权限；`OPERATOR` 的操作范围受角色和工单归属共同限制。

接口成功响应统一为：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

分页数据统一包含 `records`、`total`、`pageNum`、`pageSize`。`GlobalExceptionHandler` 统一处理参数错误、业务异常、数据完整性冲突、无权限与未预期异常，并映射为 `400`、`403`、`404`、`409`、`500`。

### 2. 模拟采集与状态恢复

```text
Spring Task（fixedDelay）
  → SimulationRuntime 是否运行
  → MonitoringService.collectOnce()
      → AtomicBoolean 防止调度与手动采集重入
      → 查询 ONLINE 的 BATTERY 设备
      → SimulationDataCollector.collect(device)
      → 写入 battery_data
      → AlarmService.evaluateBatteryData(data)
      → 累计有效周期，按配置触发自动评估
```

- 默认采集间隔 5 秒、首次延迟 8 秒，仅为 `ONLINE` 的电池组生成采样；
- 每台设备维护独立 `DeviceState`，SOC、电流方向、电压、温度、功率、循环次数和容量衰减相互关联；
- 服务重启时从最近一条监测数据和评估记录恢复 SOC、温度、循环次数与实际容量；
- `AtomicBoolean.compareAndSet(false, true)` 防止定时任务与“立即采集”并发重入；
- 异常注入只允许在线电池组，支持 `HIGH_TEMPERATURE`、`LOW_SOC`、`LOW_SOH`，在后续采集周期生效并按周期计数释放；低 SOH 注入会同步降低模拟实际容量；
- 默认每 12 个有效采集周期评估一次，可通过配置关闭。

采集与容量测量都通过 `SimulationDataCollector` 进入业务层，因此接入真实设备时可新增 MQTT/Modbus 适配器，而不改 Controller 和评估流程。

### 3. 告警去重与关闭规则

`AlarmService.raiseOrUpdate` 在事务中查询同一 `device_id + alarm_type` 且状态为 `PENDING`/`PROCESSING` 的记录。Mapper 使用 `FOR UPDATE` 锁定未关闭告警，避免同一采集链路重复插入；存在时更新最近触发时间、实际值、消息和 `trigger_count`，等级只升不降。

| 告警场景 | 默认条件 |
| --- | --- |
| `HIGH_TEMPERATURE` | 温度 ≥ 45℃；≥ 55℃ 升级为 `CRITICAL` |
| `VOLTAGE_ABNORMAL` | 电压 ≤ 42V 或 ≥ 60V |
| `LOW_SOC` | SOC ≤ 15% |
| `LOW_SOH` | 监测 SOH ≤ 80% |
| `DEVICE_OFFLINE` | 设备状态为 `OFFLINE` |
| `DEVICE_FAULT` | 设备状态为 `FAULT` |

关闭策略区分三种来源：

- 人工处理：`ADMIN`/`OPERATOR` 将未关闭告警标记为 `RESOLVED` 或 `IGNORED`；
- 工单联动：关联工单完成时自动解决尚未关闭的关联告警；
- 设备恢复：设备由 `OFFLINE`/`FAULT` 恢复为 `ONLINE` 时，自动关闭对应状态告警。

温度、电压、SOC、SOH 等数据告警在采样恢复后不会自动关闭，以避免一次瞬时恢复掩盖仍需人工确认的异常。以上阈值仅用于演示，不是实际电池工程整定值。

### 4. 工单事务、状态机与并发控制

```text
PENDING ──→ PROCESSING ──→ COMPLETED
   │             │
   └─────────────┴──────→ CANCELLED
```

- `COMPLETED`、`CANCELLED` 为终态，不能再次分配、变更状态或追加记录；
- 工单关联设备，可选关联同一设备的告警；创建关联工单时，告警由 `PENDING` 进入 `PROCESSING`；
- 管理员可分配和重新分配未终结工单；运维人员只能领取未分配工单给自己，并处理本人负责的工单；
- 工单处理人只允许启用状态且具有 `OPERATOR` 角色的用户。

并发领取没有依赖 JVM 锁，而是使用数据库原子条件更新：

```sql
UPDATE maintenance_order
SET assignee_id = #{assigneeId}
WHERE id = #{id}
  AND assignee_id IS NULL
  AND status = 'PENDING'
```

只有一个请求能得到 `1` 的受影响行数，其他并发请求得到 `0` 并返回 `409`。状态更新同样携带预期状态，运维人员版本还要求 `assignee_id` 匹配；追加处理记录时使用 `SELECT ... FOR UPDATE`。因此状态校验、流转、记录时间线和告警关闭处于一致的事务边界内。

### 5. SOH 与 RUL 模型

项目区分两种 SOH 口径：

- **监测 SOH**：模拟采集写入 `battery_data.soh`，用于低 SOH 告警、平均监测 SOH 和健康度排名；
- **容量法 SOH**：执行评估时由 `SohCalculator` 按容量公式计算并保留 4 位小数，结果独立保存到 `battery_assessment`。

```text
容量法 SOH(%) = 实际可用容量(Ah) / 额定容量(Ah) × 100
```

`RulPredictor` 对历史评估点和本次评估点做最小二乘线性回归：

```text
SOH = a + b × n
80% 演示寿命终点
预计终点循环 = (80 - a) / b
剩余循环 = max(预计终点循环 - 当前循环, 0)
剩余天数 = 剩余循环 / 平均每日循环
```

| 模型状态 | 判定条件 | 输出策略 |
| --- | --- | --- |
| `REACHED_END_OF_LIFE` | 当前 SOH ≤ 80%，或拟合终点已到达 | 剩余循环与天数按 0 |
| `INSUFFICIENT_DATA` | 输入点少于 5 个，或循环次数无变化 | 不输出有限 RUL |
| `NOT_DECAYING` | 斜率 `b ≥ 0` | 不输出有限 RUL |
| `UNRELIABLE_TREND` | `R² < 0.6` | 不输出有限 RUL |
| `EXCESSIVE_RANGE` | 剩余循环超过 50,000 次 | 不输出有限 RUL |
| `OK` | 满足模型约束 | 输出估算循环与天数 |

执行新评估时，平均每日循环由首尾评估记录的循环差与时间差估算；历史不足 2 条、跨度不足 6 小时或循环次数未增加时，回退为 `1.00 次/天`。每次评估都保存实际/额定容量、SOH、累计循环、拟合截距、斜率、`R²`、预测状态和说明，便于后续追溯和升级模型。

> 当前实际可用容量仍来自模拟器；80% 终点、最小样本数、`R²` 门槛和预测范围均为演示参数，不是真实电池检测或工业级预测结论。

### 6. 前端工程与数据可视化

前端没有停留在“请求后渲染”的简单流程，而是针对实时监控场景处理了常见异步问题：

- **认证状态**：轻量 `reactive` store 持久化 Token 与用户信息；Axios 请求拦截器自动添加 JWT，响应拦截器统一解包并处理 `401`；
- **过期响应隔离**：`useQueryState` 为每次查询递增请求序号，旧请求后返回时不能覆盖新查询的 loading、错误和数据状态；
- **详情竞态处理**：`useDetailDrawer` 在切换记录时清空旧内容、忽略旧响应，并支持失败后重试同一记录；
- **采样缺口识别**：综合当前间隔、前序间隔和后续采样节奏，区分真实断点与采样频率切换，并在图表中插入断点；
- **趋势摘要**：仅在有效点数量、时间跨度和变化幅度均满足条件时判断上升/下降，否则明确标记数据不足、时间过短、持平或趋势不明确；
- **大数据量图表**：数据密集时隐藏数据点、启用 LTTB 降采样和 large 模式，超大数据量关闭动画；
- **组件生命周期**：`LineChart` 使用 `ResizeObserver` 响应容器变化，卸载时断开观察器并释放 ECharts 实例；
- **可访问性与设计系统**：图表提供 `role="img"` 和文本摘要；颜色、字体、间距由 `tokens.css` 与 `DESIGN.md` 统一定义。

---

## 数据模型与接口

### 核心关系

```text
sys_user N ─ N sys_role

station 1 ─ N energy_device
energy_device 1 ─ N battery_data
             1 ─ N battery_assessment
             1 ─ N alarm_record
             1 ─ N maintenance_order

alarm_record 1 ─ N maintenance_order（可选关联，alarm_id 可为空）
maintenance_order 1 ─ N maintenance_record
```

### 表与关键技术设计

| 领域 | 表 | 设计要点 |
| --- | --- | --- |
| 用户权限 | `sys_user`、`sys_role`、`sys_user_role` | 用户角色多对多；BCrypt 密码；逻辑删除 |
| 储能档案 | `station`、`energy_device` | 唯一编号、外键归属、逻辑删除；设备类型与状态组合索引 |
| 运行采样 | `battery_data` | `device_id + collect_time` 联合索引；保存电压、电流、温度、SOC、监测 SOH、功率与循环次数 |
| 异常告警 | `alarm_record` | `device_id + alarm_status + alarm_type` 支撑去重查询；保存首次/最近触发、次数与处理信息 |
| 寿命评估 | `battery_assessment` | 每次评估独立留存，不覆盖历史；保存拟合参数、RUL 和模型状态 |
| 运维工单 | `maintenance_order`、`maintenance_record` | 工单状态、优先级、处理人和完成时间；处理记录按时间线保留 |

电站、设备、用户采用逻辑删除；运行数据、评估和工单记录不会被档案更新级联删除。电站存在设备时不可删除，设备存在未关闭告警或未完成工单时不可删除。

### 主要接口前缀

| 模块 | 前缀 |
| --- | --- |
| 健康检查 | `/api/health`（公开） |
| 登录与个人中心 | `/api/auth` |
| 用户、角色与工单候选人 | `/api/users`、`/api/roles` |
| 电站与设备 | `/api/stations`、`/api/devices` |
| 运行监测与模拟控制 | `/api/monitoring` |
| 告警 | `/api/alarms` |
| 寿命评估 | `/api/assessments` |
| 运维工单 | `/api/orders` |
| 首页统计 | `/api/dashboard/overview` |

---

## 快速开始

### 环境要求

- JDK 17 或更高版本；
- MySQL 8.x，服务已启动；
- Node.js 20.19+ 或 22.12+（当前已在 Node 24 环境验证）；
- 无需全局安装 Maven，后端使用 Maven Wrapper。

### 1. 配置数据库（可选）

默认连接 `127.0.0.1:3306/dess_lms`，用户名和密码均为 `root`，JDBC URL 启用自动建库。账号不同时，在启动后端前设置：

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "你的 MySQL 密码"
$env:JWT_SECRET = "请替换为至少 32 字节的随机密钥"
```

Linux / macOS 可使用 `export` 设置同名环境变量。

### 2. 启动后端

Windows PowerShell：

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Linux / macOS：

```bash
cd backend
./mvnw spring-boot:run
```

默认地址：`http://127.0.0.1:8080`

健康检查：`GET http://127.0.0.1:8080/api/health`

首次启动自动执行 `sql/schema.sql` 与 `sql/data.sql`；业务库为空且演示数据开启时，继续写入 3 座电站、10 台设备、288 条历史采样以及评估、告警和工单数据。

### 3. 启动前端

另开终端：

```bash
cd frontend
npm install
npm run dev
```

访问 `http://127.0.0.1:5173`。Vite 开发服务器将 `/api` 代理到 `http://127.0.0.1:8080`；修改后端端口时需同步调整 `frontend/vite.config.js`。

### 4. 生产构建

```powershell
cd backend
.\mvnw.cmd clean package
```

```powershell
cd frontend
npm run build
```

后端产物为 `backend/target/dess-lms-backend-1.0.0.jar`，前端产物位于 `frontend/dist/`。部署时将 `dist` 作为静态站点托管，并把同源 `/api` 反向代理到后端；开发服务器代理不会随静态产物生效。

### 关键技术配置

| 配置 | 默认值 | 说明 |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | 后端端口 |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | 本机 `dess_lms` / `root` / `root` | 数据源配置 |
| `JWT_SECRET` | 内置演示密钥 | 正式使用必须覆盖，长度至少 32 字节 |
| `app.jwt.expiration-ms` | `28800000` | Token 有效期，默认 8 小时 |
| `DEMO_DATA_ENABLED` | `true` | 业务库为空时是否生成演示数据 |
| `MONITORING_ENABLED` | `true` | 启动时模拟采集是否默认运行 |
| `monitoring.interval-ms` | `5000` | 采集间隔 |
| `monitoring.assessment-every-ticks` | `12` | 自动评估周期，`0` 为关闭 |
| `monitoring.thresholds.*` | 45 / 55 / 42 / 60 / 15 / 80 | 温度、电压、SOC、SOH 演示阈值 |

第一阶段不提供运行时配置页面，配置统一位于 `backend/src/main/resources/application.yml`，可通过环境变量或 Spring 外部配置覆盖。

---

## 默认演示账号

默认密码以 BCrypt 哈希存储，仅用于本地演示。

| 角色 | 用户名 | 默认密码 | 权限概述 |
| --- | --- | --- | --- |
| 管理员 `ADMIN` | `admin` | `Admin@123` | 全部业务与用户、角色管理 |
| 运维人员 `OPERATOR` | `operator` | `Operator@123` | 设备状态操作、立即采集、异常注入、评估、告警处理及本人负责工单 |
| 运维人员 `OPERATOR` | `operator2` | `Operator@123` | 与 `operator` 相同，用于验证工单并发领取与归属隔离 |
| 管理人员 `MANAGER` | `manager` | `Manager@123` | 业务只读访问，不含用户与角色管理 |

正式使用前必须修改默认密码、数据库凭据和 `JWT_SECRET`。

---

## 测试与质量保障

### 后端

```powershell
cd backend
.\mvnw.cmd test
```

| 测试层 | 数量 | 覆盖重点 |
| --- | ---: | --- |
| 算法单元测试 | 9 | SOH 公式与精度、RUL 正常预测及五类异常/边界状态 |
| 模拟器测试 | 3 | SOC 边界方向切换、高温异常生效 |
| 接口集成测试 | 4 | 登录、CRUD、采集、历史窗口、告警、工单权限、并发领取、评估、仪表盘与越权 |
| 合计 | **16** | JUnit 5 + MockMvc + 真实 MySQL |

集成测试使用独立数据库 `dess_lms_test`，关闭演示数据与定时采集。需要 MySQL 账号具备建库、建表和读写权限。

### 前端

```bash
cd frontend
npm test
npm run build
```

当前包含 20 个 Node 内置测试，覆盖混合采样频率缺口判断、趋势摘要、查询状态与过期响应隔离、详情抽屉竞态、SOH 口径和中性图表主题。`npm run build` 用于验证生产打包。

---

## 项目结构

```text
dess-lms/
├─ backend/
│  ├─ src/main/java/com/desslms/
│  │  ├─ algorithm/      SOH 计算与 RUL 线性回归
│  │  ├─ common/         统一响应、分页、全局异常
│  │  ├─ config/         安全、属性绑定、演示数据初始化
│  │  ├─ controller/     REST API 与角色入口
│  │  ├─ dto/ vo/ entity 请求、展示与持久化模型
│  │  ├─ mapper/         分页 SQL、聚合、行锁与条件更新
│  │  ├─ security/       JWT 过滤器、认证失败处理、退出黑名单
│  │  ├─ service/        事务、状态流转、权限归属与业务编排
│  │  └─ simulation/     状态存储、采集边界、模拟器与调度
│  └─ src/test/          算法、模拟器与 MySQL 接口集成测试
├─ frontend/
│  ├─ src/api/           Axios 实例与接口模块
│  ├─ src/components/    导航、图表、查询错误状态
│  ├─ src/composables/   查询序号、详情抽屉状态
│  ├─ src/layouts/       后台布局与个人中心
│  ├─ src/router/        路由与角色守卫
│  ├─ src/stores/        响应式认证状态
│  ├─ src/styles/        设计令牌、字体与全局样式
│  ├─ src/utils/         指标计算、趋势摘要、图表主题
│  ├─ src/views/         10 个业务视图
│  └─ tests/             Node 单元测试
├─ sql/
│  ├─ schema.sql         核心表、索引、外键与逻辑删除
│  └─ data.sql           默认角色、演示账号与关联关系
├─ 开发文档.md            需求、架构约束与第一阶段验收标准
├─ PRODUCT.md            产品定位、已确认规则与范围边界
├─ DESIGN.md             前端设计系统与界面规范
└─ README.md
```

## 项目文档

- [`开发文档.md`](开发文档.md)：需求说明、架构约束与第一阶段验收标准；
- [`PRODUCT.md`](PRODUCT.md)：产品定位、已确认业务规则与范围边界；
- [`DESIGN.md`](DESIGN.md)：Neutral Instrument 设计系统、设计令牌与组件约束。

前端生产样式的直接依据是 `frontend/src/styles/tokens.css` 与 `frontend/src/styles/index.css`；设计原型和过程截图只作为设计证据，不是生产实现依据。

---

## 技术演进方向

以下内容不属于第一阶段已实现范围，按投入产出和落地顺序规划：

### 1. 真实设备采集与消息链路

- 新增 MQTT、Modbus TCP 采集适配器，实现 `SimulationDataCollector` 的替代实现；
- 将“连接管理、消息解析、数据清洗、业务落库”拆分为独立采集网关；
- 引入消息幂等键、断线重连、离线补传与采集质量标记；
- 数据量增长后评估时序数据库或分区表，增加按时间归档与保留策略。

### 2. 实时推送与前端性能

- 使用 SSE 或 WebSocket 推送最新监测值和告警状态，替代固定间隔轮询；
- 按电站或设备划分订阅主题，处理鉴权、重连、消息去重和背压；
- 对 ECharts、Element Plus 等大依赖做按需加载和路由级拆包；
- 补充 Playwright 端到端测试和关键组件测试，覆盖实时推送与大数据量图表场景。

### 3. 认证与安全增强

- 使用 Redis 存储退出黑名单、登录限流和短期状态；
- 增加刷新 Token、密钥轮换、密码策略和强制改密；
- 为告警处理、工单流转、用户管理和评估执行增加操作审计日志；
- 在生产环境启用 HTTPS、可信反向代理头和更严格的 CORS 白名单。

### 4. 生命周期评估模型

- 将实际容量来源扩展为受控容量测试或标准化测试数据导入；
- 在循环次数之外引入温度、倍率、内阻等特征，探索多因素 SOH 模型；
- 为回归结果增加置信区间、误差分析和异常点检测；
- 为模型名称、参数和版本建立持久化记录，支持评估结果对比与回放。

### 5. 部署与可观测性

- 提供 Docker Compose，编排后端、前端静态站点、MySQL 与反向代理；
- 增加健康探针、结构化日志、指标采集和关键链路追踪；
- 为工单状态冲突、采集失败、评估拒绝预测等场景建立细分指标；
- 在 CI 中执行后端测试、前端测试、构建与镜像检查。

### 6. 测试体系升级

- 使用 Testcontainers 提供可复现的 MySQL 集成测试环境；
- 增加工单创建失败时告警状态回滚等异常路径测试；
- 覆盖前端路由权限、表单校验、实时刷新和图表交互；
- 将代码格式、静态检查、依赖检查和构建验证纳入流水线。

### 当前已知边界

- 退出登录黑名单和模拟运行状态均为单进程内存状态，不适合直接多实例部署；
- 真实采集、实时推送、操作审计与外部系统集成尚未实现；
- 当前构建存在大于 500 kB 的前端 chunk，需要通过按需加载继续优化；
- 自动化测试以算法、状态逻辑和接口集成为主，尚未覆盖浏览器端到端流程。

---

## 许可说明

当前项目资料未声明开源许可证。如需允许他人复用、修改或分发代码，请根据实际授权意图补充 `LICENSE` 文件。
