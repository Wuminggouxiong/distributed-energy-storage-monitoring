const svgNS = "http://www.w3.org/2000/svg";

// Static presentation fixture captured from the running dess-lms instance on 2026-12-28.
// The 71-point trace below is a presentation sampling of the realtime SOC/SOH stream.
const socSeries = [
  77.79, 92.06, 77.49, 63.19, 48.32, 34.07, 20.46, 34.67, 49.31, 63.54, 78.47, 91.65,
  76.5, 62.22, 47.62, 32.91, 20.97, 35.81, 50.15, 64.68, 78.99, 90.38, 76.02, 61.27,
  47.18, 32.4, 21.56, 36.27, 50.74, 65.38, 79.58, 89.77, 75.26, 60.66, 46.08, 31.78,
  22.5, 37.06, 51.68, 66.16, 80.52, 89.48, 74.82, 60.37, 45.64, 31.27, 22.82, 37.23,
  51.99, 66.34, 81.17, 89.25, 74.46, 60.14, 45.29, 31.02, 23.51, 37.48, 52.36, 66.6,
  81.52, 88.82, 74.18, 59.95, 45.02, 30.82, 23.9, 38.09, 52.75, 66.94, 81.9
];

const sohSeries = [
  94.257, 94.258, 94.242, 94.225, 94.215, 94.219, 94.232, 94.246, 94.25, 94.238,
  94.221, 94.208, 94.241, 94.244, 94.232, 94.221, 94.206, 94.201, 94.209, 94.228,
  94.236, 94.232, 94.217, 94.2, 94.193, 94.201, 94.216, 94.227, 94.226, 94.213,
  94.192, 94.184, 94.19, 94.204, 94.217, 94.218, 94.204, 94.187, 94.176, 94.179,
  94.196, 94.209, 94.211, 94.2, 94.182, 94.169, 94.171, 94.184, 94.198, 94.203,
  94.195, 94.174, 94.161, 94.161, 94.172, 94.187, 94.195, 94.186, 94.169, 94.155,
  94.151, 94.16, 94.179, 94.187, 94.181, 94.165, 94.149, 94.142, 94.153, 94.168,
  94.178
];

const signals = [
  {
    id: "sig-fault-lg4",
    level: "critical",
    levelLabel: "严重",
    title: "设备故障 · 临港4号电池舱",
    message: "设备处于故障状态，请安排检修",
    station: "临港工业园储能站",
    code: "LG-BAT-004",
    time: "09:31",
    status: "处理中"
  },
  {
    id: "sig-offline-xb6",
    level: "warning",
    levelLabel: "一般",
    title: "设备离线 · 西北6号电池舱",
    message: "设备离线，已停止生成正常运行数据",
    station: "西北风光配储站",
    code: "XB-BAT-006",
    time: "09:31",
    status: "处理中"
  },
  {
    id: "sig-temp-hd2",
    level: "warning",
    levelLabel: "一般",
    title: "温度过高 · 滨江2号电池舱",
    message: "实测 48.20℃ · 预警阈值 45.00℃",
    station: "华东滨江储能站",
    code: "HD-BAT-002",
    time: "09:13",
    status: "处理中"
  }
];

const healthRanking = [
  { rank: "01", name: "西北6号电池舱", code: "XB-BAT-006", station: "西北风光配储站", soh: 87.02 },
  { rank: "02", name: "临港4号电池舱", code: "LG-BAT-004", station: "临港工业园储能站", soh: 89.14 },
  { rank: "03", name: "临港3号电池舱", code: "LG-BAT-003", station: "临港工业园储能站", soh: 90.49 },
  { rank: "04", name: "滨江2号电池舱", code: "HD-BAT-002", station: "华东滨江储能站", soh: 92.49 },
  { rank: "05", name: "滨江1号电池舱", code: "HD-BAT-001", station: "华东滨江储能站", soh: 94.18 },
  { rank: "06", name: "西北5号电池舱", code: "XB-BAT-005", station: "西北风光配储站", soh: 97.87 }
];

const stations = [
  {
    name: "华东滨江储能站",
    code: "HD-BJ-001 · 华东",
    status: "RUNNING",
    statusLabel: "运行中",
    online: 4,
    total: 4,
    capacity: 120
  },
  {
    name: "临港工业园储能站",
    code: "LG-GY-002 · 华东",
    status: "RUNNING",
    statusLabel: "运行中",
    online: 2,
    total: 3,
    capacity: 80
  },
  {
    name: "西北风光配储站",
    code: "XB-FG-003 · 西北",
    status: "MAINTENANCE",
    statusLabel: "维护中",
    online: 2,
    total: 3,
    capacity: 200
  }
];

const toast = document.getElementById("toast");
let toastTimer;

function showToast(message) {
  window.clearTimeout(toastTimer);
  toast.textContent = message;
  toast.classList.add("is-visible");
  toastTimer = window.setTimeout(() => toast.classList.remove("is-visible"), 2400);
}

function escapeHtml(value) {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

function renderSignals(filter = "all") {
  const queue = document.getElementById("signalQueue");
  const filtered = signals.filter((signal) => filter === "all" || signal.level === filter);
  queue.innerHTML = filtered
    .map(
      (signal) => `
        <button
          class="signal-row ${signal.level === "critical" ? "is-critical" : ""}"
          type="button"
          data-signal="${escapeHtml(signal.id)}"
          aria-label="${escapeHtml(`${signal.levelLabel}：${signal.title}，${signal.message}`)}"
        >
          <span class="signal-row-level" aria-hidden="true"></span>
          <span>
            <span class="signal-row-top">
              <span class="signal-level-label">${escapeHtml(signal.levelLabel)}</span>
              <span class="signal-time">${escapeHtml(signal.time)}</span>
            </span>
            <strong>${escapeHtml(signal.title)}</strong>
            <span class="signal-message">${escapeHtml(signal.message)}</span>
            <span class="signal-row-meta">
              <span>${escapeHtml(signal.station)}</span>
              <span class="signal-code">${escapeHtml(signal.code)}</span>
              <span class="signal-state">${escapeHtml(signal.status)}</span>
            </span>
          </span>
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M5 12h14m-5-5 5 5-5 5" />
          </svg>
        </button>`
    )
    .join("");

  queue.querySelectorAll(".signal-row").forEach((row) => {
    row.addEventListener("click", () => {
      const signal = signals.find((item) => item.id === row.dataset.signal);
      showToast(`已定位信号：${signal.title} · 原型不进入正式处置流程`);
    });
  });
}

function renderHealthIndex() {
  const list = document.getElementById("healthList");
  list.innerHTML = healthRanking
    .map((item) => {
      const localScale = Math.max(0, Math.min(100, ((item.soh - 80) / 20) * 100));
      const low = item.soh < 90;
      return `
        <button
          class="health-row ${low ? "is-low" : ""}"
          type="button"
          data-health="${escapeHtml(item.code)}"
          aria-label="${escapeHtml(`${item.name}，监测 SOH ${item.soh.toFixed(2)}%`)}"
        >
          <span class="health-rank">${escapeHtml(item.rank)}</span>
          <span class="health-identity">
            <strong>${escapeHtml(item.name)}</strong>
            <small>${escapeHtml(item.code)} · ${escapeHtml(item.station)}</small>
          </span>
          <span class="health-scale" aria-hidden="true"><span style="--value:${localScale.toFixed(1)}%"></span></span>
          <span class="health-value">${item.soh.toFixed(2)}<small>%</small></span>
        </button>`;
    })
    .join("");

  list.querySelectorAll(".health-row").forEach((row) => {
    row.addEventListener("click", () => {
      const item = healthRanking.find((entry) => entry.code === row.dataset.health);
      showToast(`已定位设备：${item.name} · 正式寿命评估页保持原样`);
    });
  });
}

function renderStationMatrix() {
  const list = document.getElementById("stationList");
  list.innerHTML = stations
    .map(
      (station) => `
        <div class="station-row ${station.status === "MAINTENANCE" ? "is-maintenance" : ""}">
          <span class="station-state-dot" aria-hidden="true"></span>
          <div class="station-identity">
            <strong>${escapeHtml(station.name)}</strong>
            <small>${escapeHtml(station.code)} · <span class="station-state-text">${escapeHtml(station.statusLabel)}</span></small>
          </div>
          <div class="station-metrics">
            <span><b>${station.online}/${station.total}</b>设备在线</span>
            <span><b>${station.capacity} MW</b>装机规模</span>
          </div>
        </div>`
    )
    .join("");
}

function svgElement(tag, attributes = {}, text = "") {
  const element = document.createElementNS(svgNS, tag);
  Object.entries(attributes).forEach(([key, value]) => element.setAttribute(key, String(value)));
  if (text) element.textContent = text;
  return element;
}

const chartState = {
  svg: document.getElementById("trendChart"),
  frame: document.getElementById("chartFrame"),
  tooltip: document.getElementById("chartTooltip"),
  geometry: null,
  crosshair: null
};

function timeAt(index) {
  const startMinutes = 15 * 60;
  const span = 24 * 60 - 28;
  const value = startMinutes + (index / (socSeries.length - 1)) * span;
  const minutes = Math.round(value) % (24 * 60);
  const hours = Math.floor(minutes / 60);
  const mins = minutes % 60;
  return `${String(hours).padStart(2, "0")}:${String(mins).padStart(2, "0")}`;
}

function formatTick(minutes) {
  const normalized = ((minutes % 1440) + 1440) % 1440;
  return `${String(Math.floor(normalized / 60)).padStart(2, "0")}:${String(normalized % 60).padStart(2, "0")}`;
}

function renderChart() {
  const { svg, frame, tooltip } = chartState;
  const compact = window.innerWidth < 640;
  const width = compact ? 390 : 760;
  const height = 290;
  const renderedWidth = Math.max(280, svg.getBoundingClientRect().width || width);
  const renderScale = Math.min(1, renderedWidth / width);
  const chartTextSize = 12 / renderScale;
  const left = Math.max(compact ? 48 : 52, Math.ceil(8 + chartTextSize * 3.2));
  const right = compact ? 12 : 18;
  const plotWidth = width - left - right;
  const plotRight = left + plotWidth;
  const sohTop = 22;
  const sohBottom = 80;
  const dividerY = 98;
  const socTop = 121;
  const socBottom = 262;
  const sohMin = 94.1;
  const sohMax = 94.3;
  const socMin = 0;
  const socMax = 100;

  svg.setAttribute("viewBox", `0 0 ${width} ${height}`);
  svg.style.setProperty("--chart-text-size", `${chartTextSize.toFixed(2)}px`);
  svg.replaceChildren();
  tooltip.classList.remove("is-visible");

  const xAt = (index) => left + (index / (socSeries.length - 1)) * plotWidth;
  const ySoh = (value) => sohBottom - ((value - sohMin) / (sohMax - sohMin)) * (sohBottom - sohTop);
  const ySoc = (value) => socBottom - ((value - socMin) / (socMax - socMin)) * (socBottom - socTop);

  const labels = [
    svgElement("text", { x: left, y: 11, class: "track-label" }, "监测 SOH · 局部量程 94.10–94.30%"),
    svgElement("text", { x: left, y: dividerY + 17, class: "track-label" }, "SOC · 0–100%")
  ];
  labels.forEach((label) => svg.appendChild(label));

  [sohMax, (sohMax + sohMin) / 2, sohMin].forEach((value) => {
    const y = ySoh(value);
    svg.appendChild(svgElement("line", { x1: left, y1: y, x2: plotRight, y2: y, class: "grid-line", opacity: 0.66 }));
    svg.appendChild(svgElement("text", { x: left - 8, y: y + 3, "text-anchor": "end", class: "chart-text" }, value.toFixed(2)));
  });

  svg.appendChild(svgElement("line", { x1: left, y1: dividerY, x2: plotRight, y2: dividerY, class: "track-divider" }));

  [0, 25, 50, 75, 100].forEach((value) => {
    const y = ySoc(value);
    svg.appendChild(svgElement("line", { x1: left, y1: y, x2: plotRight, y2: y, class: "grid-line", opacity: value === 0 ? 0.95 : 0.56 }));
    svg.appendChild(svgElement("text", { x: left - 8, y: y + 3, "text-anchor": "end", class: "chart-text" }, `${value}%`));
  });

  const thresholdY = ySoc(15);
  svg.appendChild(svgElement("line", { x1: left, y1: thresholdY, x2: plotRight, y2: thresholdY, class: "threshold-line" }));
  const thresholdLabel = svgElement(
    "text",
    {
      x: plotRight - 2,
      y: thresholdY - 6,
      "text-anchor": "end",
      class: "threshold-text"
    },
    "低电量预警 15%"
  );
  svg.appendChild(thresholdLabel);

  const tickMinutes = compact
    ? [0, 360, 720, 1080]
    : [0, 288, 576, 864, 1152, 1440];
  tickMinutes.forEach((minute) => {
    const x = left + (minute / 1440) * plotWidth;
    svg.appendChild(svgElement("line", { x1: x, y1: socBottom, x2: x, y2: socBottom + 4, class: "grid-line" }));
    const anchor = minute === 0 ? "start" : minute === 1440 ? "end" : "middle";
    const label = minute === 1440 ? "14:32" : formatTick(15 * 60 + minute);
    svg.appendChild(svgElement("text", { x, y: socBottom + 20, "text-anchor": anchor, class: "chart-text" }, label));
  });

  const socPoints = socSeries.map((value, index) => [xAt(index), ySoc(value)]);
  const sohPoints = sohSeries.map((value, index) => [xAt(index), ySoh(value)]);
  const socPath = socPoints.map(([x, y], index) => `${index ? "L" : "M"}${x.toFixed(2)},${y.toFixed(2)}`).join(" ");
  const sohPath = sohPoints.map(([x, y], index) => `${index ? "L" : "M"}${x.toFixed(2)},${y.toFixed(2)}`).join(" ");
  const areaPath = `${socPath} L${plotRight.toFixed(2)},${socBottom} L${left},${socBottom} Z`;

  svg.appendChild(svgElement("path", { d: areaPath, class: "soc-area" }));
  svg.appendChild(svgElement("path", { d: sohPath, class: "soh-line" }));
  svg.appendChild(svgElement("path", { d: socPath, class: "soc-line" }));

  const endSoc = socPoints.at(-1);
  const endSoh = sohPoints.at(-1);
  svg.appendChild(svgElement("circle", { cx: endSoc[0], cy: endSoc[1], r: 7, class: "end-pulse" }));
  svg.appendChild(svgElement("circle", { cx: endSoh[0], cy: endSoh[1], r: 3.7, class: "end-point soh" }));
  svg.appendChild(svgElement("circle", { cx: endSoc[0], cy: endSoc[1], r: 4.2, class: "end-point soc" }));

  const crosshair = svgElement("g", { class: "crosshair" });
  const crosshairLine = svgElement("line", { x1: 0, y1: sohTop - 2, x2: 0, y2: socBottom, class: "crosshair-line" });
  const crosshairSoh = svgElement("circle", { cx: 0, cy: 0, r: 4, fill: "#7dd3c7", class: "crosshair-dot" });
  const crosshairSoc = svgElement("circle", { cx: 0, cy: 0, r: 4.4, fill: "#56d1a5", class: "crosshair-dot" });
  crosshair.append(crosshairLine, crosshairSoh, crosshairSoc);
  svg.appendChild(crosshair);

  chartState.geometry = {
    width,
    left,
    plotWidth,
    crosshair,
    crosshairLine,
    crosshairSoh,
    crosshairSoc,
    xAt,
    ySoc,
    ySoh,
    frame,
    tooltip,
    svg
  };
}

function updateCrosshair(event) {
  const geometry = chartState.geometry;
  if (!geometry) return;
  const { width, left, plotWidth, crosshair, crosshairLine, crosshairSoh, crosshairSoc, ySoc, ySoh, frame, tooltip, svg } = geometry;
  const rect = svg.getBoundingClientRect();
  const relativeX = Math.max(0, Math.min(rect.width, event.clientX - rect.left));
  const svgX = (relativeX / rect.width) * width;
  const ratio = Math.max(0, Math.min(1, (svgX - left) / plotWidth));
  const index = Math.round(ratio * (socSeries.length - 1));
  const x = left + (index / (socSeries.length - 1)) * plotWidth;
  const socY = ySoc(socSeries[index]);
  const sohY = ySoh(sohSeries[index]);

  crosshair.classList.add("is-visible");
  crosshairLine.setAttribute("x1", x);
  crosshairLine.setAttribute("x2", x);
  crosshairSoc.setAttribute("cx", x);
  crosshairSoc.setAttribute("cy", socY);
  crosshairSoh.setAttribute("cx", x);
  crosshairSoh.setAttribute("cy", sohY);

  tooltip.innerHTML = `
    <span class="tooltip-time">${timeAt(index)} · 演示采样</span>
    <span class="tooltip-row"><span><i style="background:#56d1a5"></i>SOC</span><strong>${socSeries[index].toFixed(2)}%</strong></span>
    <span class="tooltip-row"><span><i style="background:#7dd3c7"></i>监测 SOH</span><strong>${sohSeries[index].toFixed(3)}%</strong></span>`;
  const frameRect = frame.getBoundingClientRect();
  const tooltipWidth = 154;
  const relativeFrameX = event.clientX - frameRect.left;
  const tooltipLeft = Math.max(4, Math.min(frameRect.width - tooltipWidth - 4, relativeFrameX + 12));
  tooltip.style.left = `${tooltipLeft}px`;
  tooltip.style.top = "48px";
  tooltip.classList.add("is-visible");
}

function hideCrosshair() {
  chartState.geometry?.crosshair.classList.remove("is-visible");
  chartState.geometry?.tooltip.classList.remove("is-visible");
}

function bindChartPointer() {
  const svg = chartState.svg;
  svg.addEventListener("pointermove", updateCrosshair);
  svg.addEventListener("pointerdown", updateCrosshair);
  svg.addEventListener("pointerleave", hideCrosshair);
  svg.addEventListener("blur", hideCrosshair);
}

function initInteractions() {
  renderSignals("all");
  renderHealthIndex();
  renderStationMatrix();
  renderChart();
  bindChartPointer();

  const filterButtons = [...document.querySelectorAll(".filter-chip")];
  filterButtons.forEach((button) => {
    button.setAttribute("aria-pressed", String(button.classList.contains("is-active")));
    button.addEventListener("click", () => {
      filterButtons.forEach((candidate) => {
        const active = candidate === button;
        candidate.classList.toggle("is-active", active);
        candidate.setAttribute("aria-pressed", String(active));
      });
      renderSignals(button.dataset.filter);
    });
  });

  const refreshButton = document.getElementById("refreshButton");
  refreshButton.addEventListener("click", () => {
    refreshButton.classList.remove("is-spinning");
    void refreshButton.offsetWidth;
    refreshButton.classList.add("is-spinning");
    const now = new Date();
    document.getElementById("lastSync").textContent = now.toLocaleTimeString("zh-CN", {
      hour12: false,
      hour: "2-digit",
      minute: "2-digit",
      second: "2-digit"
    });
    showToast("演示快照已刷新 · 当前原型使用静态视觉数据");
    window.setTimeout(() => refreshButton.classList.remove("is-spinning"), 700);
  });

  document.getElementById("userChip").addEventListener("click", () => {
    showToast("当前视角：系统管理员 · 原型仅展示 Dashboard 视觉方向");
  });

  document.querySelectorAll("[data-route], [data-destination]").forEach((link) => {
    link.addEventListener("click", (event) => {
      event.preventDefault();
      const label = link.textContent.trim().replace(/\s+/g, " ");
      showToast(`${label}：原型仅覆盖 Dashboard，正式业务页面保持现状`);
      closeRail();
    });
  });

  const rail = document.getElementById("rail");
  const menuButton = document.getElementById("mobileMenu");
  const backdrop = document.getElementById("railBackdrop");
  const workspace = document.querySelector(".workspace");
  const mobileQuery = window.matchMedia("(max-width: 820px)");
  const focusableSelector = 'a[href], button:not([disabled]), [tabindex]:not([tabindex="-1"])';

  function railFocusableItems() {
    return [...rail.querySelectorAll(focusableSelector)].filter(
      (element) => !element.inert && element.getClientRects().length > 0
    );
  }

  function openRail() {
    if (!mobileQuery.matches) return;
    rail.inert = false;
    rail.removeAttribute("aria-hidden");
    rail.classList.add("is-open");
    workspace.inert = true;
    menuButton.setAttribute("aria-expanded", "true");
    backdrop.setAttribute("aria-hidden", "false");
    window.requestAnimationFrame(() => railFocusableItems()[0]?.focus());
  }

  function closeRail({ restoreFocus = true } = {}) {
    rail.classList.remove("is-open");
    menuButton.setAttribute("aria-expanded", "false");
    backdrop.setAttribute("aria-hidden", "true");
    if (mobileQuery.matches) {
      rail.inert = true;
      rail.setAttribute("aria-hidden", "true");
      workspace.inert = false;
      if (restoreFocus) window.requestAnimationFrame(() => menuButton.focus());
    }
  }

  function syncRailMode() {
    if (mobileQuery.matches) {
      if (!rail.classList.contains("is-open")) {
        rail.inert = true;
        rail.setAttribute("aria-hidden", "true");
        workspace.inert = false;
      }
      return;
    }
    rail.classList.remove("is-open");
    rail.inert = false;
    rail.removeAttribute("aria-hidden");
    workspace.inert = false;
    menuButton.setAttribute("aria-expanded", "false");
    backdrop.setAttribute("aria-hidden", "true");
  }

  window.closeRail = closeRail;
  menuButton.addEventListener("click", () => {
    if (rail.classList.contains("is-open")) closeRail();
    else openRail();
  });
  backdrop.addEventListener("click", closeRail);
  mobileQuery.addEventListener("change", syncRailMode);
  syncRailMode();

  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape") {
      if (rail.classList.contains("is-open")) closeRail();
      hideCrosshair();
      return;
    }
    if (event.key !== "Tab" || !rail.classList.contains("is-open")) return;
    const items = railFocusableItems();
    if (!items.length) return;
    const first = items[0];
    const last = items.at(-1);
    const focusInsideRail = rail.contains(document.activeElement);
    if (event.shiftKey && (!focusInsideRail || document.activeElement === first)) {
      event.preventDefault();
      last.focus();
    } else if (!event.shiftKey && (!focusInsideRail || document.activeElement === last)) {
      event.preventDefault();
      first.focus();
    }
  });

  let resizeFrame;
  window.addEventListener("resize", () => {
    window.cancelAnimationFrame(resizeFrame);
    resizeFrame = window.requestAnimationFrame(() => {
      renderChart();
    });
  });
}

initInteractions();
