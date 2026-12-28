# Signal Desk Visual Language A/B

本目录包含两个与原始 `prototypes/signal-desk/` 隔离的视觉语言变体。两版共用完全相同的页面结构、数据、SVG 图表、交互脚本、字体与响应式规则，只通过各自的 `theme.css` 表达不同色彩与材质判断。

## 预览

当前已运行的本地地址：

- Variant A：<http://127.0.0.1:5181>
- Variant B：<http://127.0.0.1:5182>
- 原始 Signal Desk：<http://127.0.0.1:5180>

如需重新启动：

```powershell
cd E:\dess-lms\prototypes\signal-desk-variants\a-graphite-porcelain
python -m http.server 5181 --bind 127.0.0.1

cd E:\dess-lms\prototypes\signal-desk-variants\b-warm-mineral
python -m http.server 5182 --bind 127.0.0.1
```

## 目录

- `a-graphite-porcelain/`：Variant A，Graphite & Porcelain。
- `b-warm-mineral/`：Variant B，Warm Mineral。
- `review/`：两版在 1440×900、1100×900、390×844 下的真实浏览器截图。
- `ab-design-notes.md`：A/B 视觉语言差异、取舍与交互细节说明。

每个变体目录均为可独立运行的静态实例，包含：

- `index.html`
- `signal-desk.css`：与原始 Signal Desk 完全相同的布局与基础样式。
- `signal-desk.js`：与原始 Signal Desk 完全相同的业务数据、图表和交互逻辑。
- `theme.css`：该变体唯一的视觉语言差异文件。
- `assets/fonts/`：自托管 Manrope、Barlow Semi Condensed、IBM Plex Mono。

## 实验控制

- 原始 `prototypes/signal-desk/` 未被覆盖。
- 三个实例的 `signal-desk.js` SHA-256 前缀相同。
- 三个实例的 `signal-desk.css` SHA-256 前缀相同。
- 正式 Vue 页面、后端、数据库与设计规范均未修改。
