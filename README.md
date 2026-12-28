# 分布式储能电站运行监测与寿命评估管理系统

## 项目简介

本项目是“分布式储能电站运行监测与寿命评估管理系统”的第一阶段实现，面向课程设计与 Java Web 学习场景。系统采用前后端分离架构，围绕以下业务形成可运行、可演示、可验证的闭环：

> 用户登录 → 管理电站与设备 → 模拟采集运行数据 → 实时/历史监测 → 自动检测并合并告警 → 运维人员处理告警 → 创建并完成工单 → 基于历史数据计算 SOH、估算 RUL → 查看评估报告与首页统计

第一阶段不接入真实储能硬件，运行数据由**模拟采集器**生成并真实写入 MySQL；系统架构已为后续接入 MQTT、Modbus 等真实采集方式保留接口边界。

## 技术栈

| 层次 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot 3.3.5、Spring MVC、Spring Validation、Spring Security 6、JWT、MyBatis-Plus 3.5.7 |
| 数据库 | MySQL 8.x（开发和验证环境为 MySQL 8.4） |
| 前端 | Vue 3.5、Vite 8、Element Plus 2.8、Axios、ECharts 6、Vue Router 4 |
| 测试 | JUnit 5、Spring Boot Test、MockMvc、MySQL 测试库 |
| 构建 | Maven Wrapper（`mvnw` / `mvnw.cmd`）、npm |

## 项目结构

```text
dess-lms/
├─ backend/                              Spring Boot 后端
│  ├─ .mvn/                              Maven Wrapper 配置
│  ├─ mvnw / mvnw.cmd                    Maven Wrapper 启动脚本
│  ├─ pom.xml
│  └─ src/
│     ├─ main/java/com/desslms/
│     │  ├─ algorithm/                  SOH 计算器、RUL 线性回归预测器
│     │  ├─ common/                     统一响应、分页、异常处理
│     │  ├─ config/                     安全、MyBatis-Plus、演示数据初始化
│     │  ├─ controller/                 REST 接口
│     │  ├─ dto/                        请求参数对象及校验
│     │  ├─ entity/                     数据库实体
│     │  ├─ mapper/                     MyBatis-Plus Mapper 与查询 SQL
│     │  ├─ security/                   JWT、认证过滤器、退出登录黑名单
│     │  ├─ service/                    业务服务
│     │  ├─ simulation/                 模拟状态机、采集器、定时调度
│     │  └─ vo/                         前端展示对象
│     ├─ main/resources/
│     │  ├─ application.yml
│     │  └─ application-test.yml
│     └─ test/java/com/desslms/          单元测试与接口集成测试
├─ frontend/                             Vue 3 前端
│  ├─ src/
│  │  ├─ api/                            Axios 封装与接口模块
│  │  ├─ components/                     SideNav、LineChart 等复用组件
│  │  ├─ layouts/                        后台管理布局与个人中心
│  │  ├─ router/                         路由与角色守卫
│  │  ├─ stores/                         登录状态
│  │  ├─ styles/                         全局设计变量与响应式样式
│  │  ├─ utils/                          字典、格式化、ECharts 指标配置
│  │  └─ views/                          登录、仪表盘及 9 个业务页面
│  ├─ package.json
│  └─ vite.config.js
├─ sql/
│  ├─ schema.sql                         核心表、索引、外键与约束
│  └─ data.sql                           默认角色与加密测试账号
├─ 开发文档.md                            原始需求与开发说明
└─ README.md
```

## 数据库初始化

### 方式一：启动时自动初始化（推荐）

`backend/src/main/resources/application.yml` 默认数据源为：

```text
jdbc:mysql://127.0.0.1:3306/dess_lms?createDatabaseIfNotExist=true...
用户名：root
密码：root
```

启动后端时会自动完成：

1. 创建 `dess_lms` 数据库；
2. 执行 `sql/schema.sql` 创建表和索引；
3. 执行 `sql/data.sql` 写入 3 个角色和 4 个默认测试账号；
4. 若 `station` 表为空且 `app.demo-data.enabled=true`，由 `DemoDataInitializer` 写入演示电站、设备、历史监测数据、评估记录、告警与工单。

如果本机 MySQL 账号不同，可通过环境变量覆盖，无需修改源码：

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "你的密码"
$env:DB_URL = "jdbc:mysql://127.0.0.1:3306/dess_lms?createDatabaseIfNotExist=true&useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false"
```

### 方式二：手工导入 SQL

先创建数据库：

```sql
CREATE DATABASE IF NOT EXISTS dess_lms
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;
```

然后依次导入：

```bash
mysql -u root -p dess_lms < sql/schema.sql
mysql -u root -p dess_lms < sql/data.sql
```

只导入 SQL 后，业务表演示数据为空；直接启动后端会自动补充演示数据。

### 核心数据表

| 表名 | 用途 |
| --- | --- |
| `sys_user` / `sys_role` / `sys_user_role` | 用户、角色及多对多关系 |
| `station` | 储能电站档案 |
| `energy_device` | 电池组（BATTERY）、BMS、PCS 设备档案 |
| `battery_data` | 运行监测历史数据，`device_id + collect_time` 联合索引 |
| `alarm_record` | 异常告警及去重、处理信息 |
| `battery_assessment` | 每次 SOH/RUL 评估的独立历史结果 |
| `maintenance_order` | 关联设备、告警、处理人的运维工单 |
| `maintenance_record` | 工单处理过程记录 |

电站、设备和用户采用逻辑删除；设备删除前会检查未关闭告警和未完成工单。运行数据、评估记录和工单记录不会因为档案更新而丢失。

## 启动方式

### 环境要求

- Java 17 或以上
- MySQL 8.x，且 MySQL 服务已启动
- Node.js 20.19+ 或 22.12+（本项目在 Node 24 下验证）
- 不需要全局安装 Maven，项目自带 Wrapper

### 1. 启动后端

Windows PowerShell：

```powershell
cd E:\dess-lms\backend
.\mvnw.cmd spring-boot:run
```

Linux / macOS：

```bash
cd backend
./mvnw spring-boot:run
```

默认后端地址：`http://127.0.0.1:8080`  
健康检查：`GET http://127.0.0.1:8080/api/health`

### 2. 启动前端

另开一个终端：

```powershell
cd E:\dess-lms\frontend
npm install
npm run dev
```

访问：`http://127.0.0.1:5173`

Vite 已将 `/api` 代理到 `http://127.0.0.1:8080`，前端无需额外配置跨域地址。

### 3. 生产构建

```powershell
cd backend
.\mvnw.cmd clean package

cd ..\frontend
npm run build
```

后端产物为 `backend/target/dess-lms-backend-1.0.0.jar`；前端产物位于 `frontend/dist/`。

## 默认测试账号

密码均以 BCrypt 哈希形式存储，数据库中不保存明文。

| 角色 | 用户名 | 默认密码 | 主要权限 |
| --- | --- | --- | --- |
| 管理员 | `admin` | `Admin@123` | 用户、电站、设备、采集控制，以及查看和处理全部业务 |
| 运维人员 | `operator` | `Operator@123` | 查看运行数据、处理告警、创建和处置被分配的工单 |
| 运维人员 | `operator2` | `Operator@123` | 同上，用于验证工单分配约束 |
| 管理人员 | `manager` | `Manager@123` | 查看仪表盘、档案、监测、告警、评估报告和工单，不可修改 |

> 以上账号仅用于课程演示。实际部署前必须修改默认密码与 `JWT_SECRET`。

## 核心功能说明

### 1. 登录与权限

- `POST /api/auth/login` 校验用户名、密码、账号状态与角色，成功后签发 JWT。
- Spring Security 过滤器保护除登录和健康检查外的全部接口。
- `@PreAuthorize` 在方法与接口层控制管理员、运维人员、管理人员权限。
- 未登录返回统一 `401` 结构，无权限返回统一 `403` 结构。
- 退出登录会把当前 Token 放入进程内黑名单；生产环境可替换为 Redis。
- 用户可在右上角“个人中心”修改姓名、手机号、邮箱和密码；管理员可维护用户、角色、状态和重置密码。

### 2. 电站与设备管理

- 电站支持分页、按名称/编号、地区、状态筛选，以及新增、编辑、逻辑删除和详情查看。
- 设备支持分页、按电站、类型、状态筛选，以及新增、编辑、逻辑删除和状态更新。
- 电站下仍有设备时不允许删除电站；设备有未关闭告警或未完成工单时不允许删除。
- 设备类型包括 `BATTERY`、`BMS`、`PCS`；只有电池组提供 SOC/SOH 等监测与寿命评估。
- 设备状态包括 `ONLINE`、`OFFLINE`、`FAULT`、`MAINTENANCE`。切换为离线或故障时自动生成状态告警；恢复在线时自动关闭对应状态告警。

### 3. 运行监测与模拟采集

- 模拟采集默认每 5 秒执行一次，由 Spring Task 调度，也可在“实时监测”页面启动、暂停或立即采集。
- 只为 `device_type=BATTERY` 且状态为 `ONLINE` 的设备生成正常运行数据。
- 数据持久化后，前端从后端查询最新值与历史区间数据，使用 ECharts 展示电压、电流、温度、SOC、监测 SOH、功率六类曲线。
- 历史数据页面支持电站/设备筛选、最近 6/24/72 小时或自定义时间范围、指标切换和原始采样表分页。
- 实时监测页面会定时拉取最新值；页面的“模拟异常”菜单可注入高温、低 SOC、低 SOH 三类异常，便于演示自动告警。

### 4. 异常告警与去重

演示阈值集中在 `application.yml` 的 `monitoring.thresholds` 中：

| 告警 | 触发条件 | 等级 |
| --- | --- | --- |
| `HIGH_TEMPERATURE` | 温度 ≥ 45℃；≥ 55℃ 升级为严重 | 一般 / 严重 |
| `VOLTAGE_ABNORMAL` | 电压 ≤ 42V 或 ≥ 60V | 严重 |
| `LOW_SOC` | SOC ≤ 15% | 一般 |
| `LOW_SOH` | 监测 SOH ≤ 80% | 严重 |
| `DEVICE_OFFLINE` | 设备状态切换为离线 | 一般 |
| `DEVICE_FAULT` | 设备状态切换为故障 | 严重 |

以上阈值仅用于模拟演示，不代表任何真实电池型号的工程整定值。

告警去重规则：采集判定异常时，查询同一 `device_id + alarm_type` 且状态为 `PENDING` 或 `PROCESSING` 的记录；若存在，只更新最近触发时间、实际值、消息、等级（只升不降）和 `trigger_count + 1`，不会每次采集都新增记录。运维人员可处理为 `RESOLVED` 或 `IGNORED`。

### 5. 运维工单

- 工单关联具体设备，可选关联触发告警；从告警创建工单后，告警自动进入 `PROCESSING`。
- 支持创建、分配、更新状态和追加处理记录；状态流转为：

```text
PENDING → PROCESSING → COMPLETED
   └──────────┴──────→ CANCELLED
```

- `COMPLETED`、`CANCELLED` 为终态；完成工单时记录完成时间，关联告警自动关闭为 `RESOLVED`。
- 重要操作使用事务，并自动写入 `maintenance_record` 时间线。
- 管理员可分配、重新分配并管理全部工单；运维人员只能先领取未分配工单或处理已分配给自己的工单，不能处理或改派他人已分配工单；工单处理人仅允许启用状态的运维人员。

### 6. 首页仪表盘

首页数据全部来自后端聚合查询：电站总数、设备总数、在线数、故障数、待处理告警数、平均监测 SOH、电站状态分布、设备健康度排名、最近告警，以及所选电池组近 24 小时趋势。

## 核心业务流程

1. 管理员登录系统；
2. 在“电站管理”创建电站，在“设备管理”创建多个电池组/BMS/PCS；
3. 启动模拟采集（默认已启动），观察“实时监测”数据持续更新；
4. 在“历史数据”按时间范围查看运行曲线与原始记录；
5. 在实时监测页对在线电池组注入高温异常；
6. 下一轮采集触发 `HIGH_TEMPERATURE` 告警；连续异常只更新同一告警的触发次数；
7. 运维人员登录，在“告警管理”查看详情并标记已解决或忽略，也可直接创建关联工单；
8. 在“运维工单”分配处理人，开始处理、追加维修记录并完成工单；
9. 在“寿命评估”选择电池组，执行评估，查看容量法 SOH、历史衰减曲线、线性回归与剩余寿命估算；
10. 返回首页查看最新统计、健康度排名和告警摘要。

## 模拟数据采集说明

模拟采集相关类位于 `com.desslms.simulation`：

- `SimulationStateStore`：为每台设备维护独立状态，包括 SOC、温度、电流、累计循环、实际容量、充放电方向与模拟异常；
- `SimulationDataCollector`：采集边界接口，便于以后替换为 MQTT/Modbus 采集实现；
- `SimulatedDataCollector`：根据当前状态生成一组相互关联的数据；
- `SimulationScheduler`：按配置间隔调用 `MonitoringService.collectOnce()`；
- `MonitoringService`：只负责编排“采集 → 持久化 → 异常检测 → 周期性评估”，不把模拟算法堆积在定时任务中。

主要模拟规律：

- SOC 到高/低边界时切换充电或放电方向，电流符号随方向变化；
- 电压由 SOC 和电流共同决定，充电时端电压升高、放电时降低；
- 温度跟随电流大小并以惯性趋近目标温度，因此注入高温后不会瞬间恢复；
- 累计循环按吞吐量折算，容量随循环缓慢衰减，SOH 不会每轮随机跳变；
- 每台设备有独立状态，服务重启后会从最近一条监测/评估记录恢复初始状态；
- 离线、故障和维护中的设备不参与正常数据生成。

## SOH 与 RUL 算法说明

### 概念区分

- **SOC**：当前剩余电量百分比；
- **SOH**：电池健康状态，表示当前实际可用容量相对额定容量的比例；
- **RUL**：剩余使用寿命，由历史健康度衰减趋势估算。

监测数据中的 `soh` 是采集侧的模拟监测值；评估记录中的 `soh` 是由独立的容量测量源得到的实际可用容量按公式计算，两者来源分开。

### SOH 计算

`SohCalculator` 实现：

```text
SOH(%) = 实际可用容量(Ah) / 额定容量(Ah) × 100
```

结果保留 4 位小数。每次执行评估都会把额定容量、实际容量、SOH、累计循环和评估时间保存到 `battery_assessment`。

### 衰减趋势与 RUL 预测

`RulPredictor` 对历史评估记录中的 `(累计循环次数 n, SOH)` 做最小二乘线性回归：

```text
SOH = a + b × n
```

以 `SOH = 80%` 作为演示寿命终点：

```text
预计终点循环次数 = (80 - a) / b
RUL 剩余循环次数 = max(预计终点循环次数 - 当前循环次数, 0)
RUL 剩余天数 = 剩余循环次数 / 平均每日循环次数
```

为避免输出不可靠结果，模型作如下处理：

| 状态 | 条件 | 处理 |
| --- | --- | --- |
| `INSUFFICIENT_DATA` | 历史评估点少于 5 条，或循环次数无变化 | 不输出 RUL |
| `NOT_DECAYING` | 拟合斜率 `b ≥ 0` | 不输出有限 RUL |
| `UNRELIABLE_TREND` | 拟合优度 `R² < 0.6` | 不输出 RUL |
| `EXCESSIVE_RANGE` | 估算剩余循环超过 50,000 次 | 不输出有限 RUL |
| `REACHED_END_OF_LIFE` | 当前 SOH ≤ 80% | 剩余循环与天数按 0 计 |
| `OK` | 满足上述条件 | 标记为估算值并输出剩余循环与天数 |

平均每日循环由首尾评估记录的循环差与时间差推算；历史跨度不足 6 小时时使用 1 次/天的保守演示假设。

> 该模型是课程设计使用的简化线性模型，不是工业级电池寿命预测模型。前端与报告接口均明确标记“估算值”及模型说明。

## 统一接口约定

成功响应：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

分页数据统一为：

```json
{
  "records": [],
  "total": 0,
  "pageNum": 1,
  "pageSize": 10
}
```

主要接口前缀：

| 模块 | 接口前缀 |
| --- | --- |
| 认证与个人中心 | `/api/auth` |
| 用户与角色 | `/api/users`、`/api/roles` |
| 电站 | `/api/stations` |
| 设备 | `/api/devices` |
| 运行监测与模拟控制 | `/api/monitoring` |
| 告警 | `/api/alarms` |
| 寿命评估 | `/api/assessments` |
| 运维工单 | `/api/orders` |
| 首页统计 | `/api/dashboard/overview` |

## 测试

运行全部后端测试：

```powershell
cd backend
.\mvnw.cmd test
```

测试使用独立数据库 `dess_lms_test`，不会写入演示库 `dess_lms`。需保证本机 MySQL 可用且默认账号能创建该库。

当前包含 16 个后端测试：

- `SohCalculatorTest`：容量比计算、精度与非法容量；
- `RulPredictorTest`：正常线性衰减、数据不足、无衰减、低相关、范围过大、已达寿命终点；
- `SimulatedDataCollectorTest`：SOC 上下限充放电方向切换与高温异常注入；
- `BusinessFlowIntegrationTest`：通过真实 HTTP 接口验证登录、电站/设备 CRUD、模拟采集、完整时间窗口历史查询、异常注入、告警去重与处理、工单领取/分配/处置权限、并发领取原子性、工单状态闭环、SOH/RUL 评估、仪表盘、逻辑删除与角色越权。

前端验证命令：

```powershell
cd frontend
npm test
npm run build
```

前端 `npm test` 使用 Node 内置测试运行器，覆盖混合采样频率的缺口判断和查询状态请求序号，不新增测试框架依赖。

## 后续扩展方向

1. 用 MQTT、Modbus 适配器实现 `SimulationDataCollector` 的替代实现，接入真实设备数据；
2. 用 WebSocket 或 SSE 推送实时监测与告警通知；
3. 引入 Redis 管理 Token 黑名单、缓存统计和分布式告警状态；
4. 增加 Excel 数据导出、PDF 评估报告导出和操作审计日志；
5. 引入多因素 SOH 模型、置信区间与预测误差分析；
6. 增加 Docker Compose 一键部署与数据归档任务；
7. 在角色模型基础上扩展更细粒度的菜单与数据权限。

以上扩展不属于第一阶段范围，当前版本未提前引入复杂中间件或机器学习平台。
