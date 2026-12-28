# Signal Desk 视觉原型

这是 `dess-lms` Dashboard 的独立高保真视觉方向原型，不属于正式 Vue 业务页面。

## 预览

直接打开：

```text
E:\dess-lms\prototypes\signal-desk\index.html
```

或在本目录启动任意静态文件服务，例如：

```powershell
cd E:\dess-lms\prototypes\signal-desk
python -m http.server 5180 --bind 127.0.0.1
```

然后访问 `http://127.0.0.1:5180`。

## 文件

- `index.html`：语义结构与 Dashboard 原型内容。
- `signal-desk.css`：Signal Desk 令牌、Layout、Surface、Typography 与响应式规则。
- `signal-desk.js`：静态演示数据、SVG 双轨趋势图、信号筛选和原型交互。
- `assets/fonts/`：自托管 Manrope、Barlow Semi Condensed 与 IBM Plex Mono，保证跨系统字体角色一致。

## 数据口径

页面使用 2026-12-28 14:32 左右的运行快照作为字段依据：

- 总览：3 座电站、10 台设备、8 台在线、1 台故障、0 条待处理告警、平均监测 SOH 91.84%。
- 选中设备：滨江1号电池舱 `HD-BAT-001`，SOC 81.29%，监测 SOH 94.18%。
- 寿命评估快照：容量法 SOH 94.16%，RUL 估算 1,160.57 天、1,775.67 次剩余循环。
- 告警、健康排名与电站状态均来自现有系统字段。

趋势图使用真实实时采样流的 71 个展示采样点，并将其均匀映射到原型时间轴，仅用于视觉验证。页面底部已明确标注“独立视觉原型”和演示数据性质。本原型不调用业务接口、不修改数据库，也不覆盖 `DESIGN.md`、`.impeccable/design-full.md` 或 `.impeccable/design.json`。
