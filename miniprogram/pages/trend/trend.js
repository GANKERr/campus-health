// pages/trend/trend.js 趋势分析独立页
const app = getApp();
const request = require('../../utils/request');
const util = require('../../utils/util');

// 各指标的展示配置：颜色 / 单位 / 小数位
const METRICS = {
  temperature: { label: '体温', unit: '℃',   color: '#2E8B57', digits: 1 },
  steps:       { label: '步数', unit: '步',   color: '#378ADD', digits: 0 },
  sleepHours:  { label: '睡眠', unit: 'h',    color: '#7F77DD', digits: 1 },
  heartRate:   { label: '心率', unit: '次/分', color: '#D4537E', digits: 0 }
};

// 画布内边距
const PAD_L = 42, PAD_R = 18, PAD_T = 22, PAD_B = 34;
// 每个数据点期望的最小横向间距（px），用于决定一屏显示多少个点
const PER_DAY = 38;

Page({
  data: {
    util,
    days: 7,
    chartType: 'temperature',
    chartData: [],
    loading: true,
    summary: [],
    canvasWidth: 300,
    canvasHeight: 240,
    visibleCount: 7,
    viewStart: 0,        // 视窗起始位置（可为小数，拖动时连续平移）
    draggable: false,
    thumbLeft: 0,
    thumbWidth: 100
  },

  onLoad() {
    this.canvas = null;
    this.ctx = null;
    this.stepX = PER_DAY;
    this.touchStartX = 0;
    this.touchStartView = 0;
    if (!app.checkLogin()) return;
    this.loadData(this.data.days);
  },

  onUnload() {
    this.canvas = null;
    this.ctx = null;
  },

  // 切换时间范围
  onDays(e) {
    const days = Number(e.currentTarget.dataset.days);
    this.setData({ days });
    this.loadData(days);
  },

  // 切换指标
  onChartType(e) {
    this.setData({ chartType: e.currentTarget.dataset.value });
    this.drawChart();
  },

  loadData(days) {
    request.get('/record/recent?days=' + days, {}, true)
      .then((list) => {
        const data = list || [];
        const summary = this.buildSummary(data);
        this.setData({ chartData: data, loading: false, summary }, () => {
          this.layoutChart();
        });
      })
      .catch(() => {
        this.setData({ loading: false });
      });
  },

  // 测量容器宽度，算出一屏可显示的点数，并把视窗定位到最新数据
  layoutChart() {
    wx.createSelectorQuery()
      .select('.chart-wrap')
      .boundingClientRect((rect) => {
        const w = (rect && rect.width) || 320;
        const chartW = w - PAD_L - PAD_R;
        const visible = Math.max(3, Math.floor(chartW / PER_DAY) + 1);
        const total = this.data.chartData.length;
        const start = Math.max(0, total - visible);
        this.setData({
          canvasWidth: w,
          visibleCount: visible,
          viewStart: start
        }, () => {
          this.refreshView(true);
        });
      })
      .exec();
  },

  // 统一刷新：计算是否可拖动、进度条位置，并重绘
  refreshView(redraw) {
    const total = this.data.chartData.length;
    const visible = this.data.visibleCount;
    const maxStart = Math.max(0, total - visible);
    const draggable = maxStart > 0.01;
    const viewStart = Math.min(Math.max(this.data.viewStart, 0), maxStart);

    let thumbLeft = 0;
    let thumbWidth = 100;
    if (draggable) {
      thumbWidth = Math.max(14, Math.min(100, (visible / total) * 100));
      thumbLeft = maxStart > 0 ? (viewStart / maxStart) * (100 - thumbWidth) : 0;
    }

    this.setData({ draggable, viewStart, thumbLeft, thumbWidth });
    if (redraw) this.drawChart();
  },

  // 只更新进度条（拖动过程中避免多余 setData）
  syncThumb() {
    const total = this.data.chartData.length;
    const visible = this.data.visibleCount;
    const maxStart = Math.max(0, total - visible);
    if (maxStart <= 0.01) return;
    const viewStart = Math.min(Math.max(this.data.viewStart, 0), maxStart);
    const thumbWidth = Math.max(14, Math.min(100, (visible / total) * 100));
    const thumbLeft = (viewStart / maxStart) * (100 - thumbWidth);
    this.setData({ thumbLeft, thumbWidth });
  },

  // ---------- 手势拖动 ----------
  onTouchStart(e) {
    if (!this.data.draggable) return;
    const t = e.touches && e.touches[0];
    if (!t) return;
    this.touchStartX = t.clientX;
    this.touchStartY = t.clientY;
    this.touchStartView = this.data.viewStart;
    this.touchAxis = '';
  },

  onTouchMove(e) {
    if (!this.data.draggable) return;
    const t = e.touches && e.touches[0];
    if (!t) return;
    const dx = t.clientX - this.touchStartX;
    const dy = t.clientY - this.touchStartY;

    // 先判定主方向：竖向为主就交回页面滚动，避免误触发平移
    if (!this.touchAxis) {
      if (Math.abs(dx) < 4 && Math.abs(dy) < 4) return;
      this.touchAxis = Math.abs(dx) >= Math.abs(dy) ? 'x' : 'y';
    }
    if (this.touchAxis !== 'x') return;

    const stepX = this.stepX || PER_DAY;
    const total = this.data.chartData.length;
    const maxStart = Math.max(0, total - this.data.visibleCount);

    // 手指向右拖 -> 视窗向左移（回看更早的数据）
    let ns = this.touchStartView - dx / stepX;
    ns = Math.min(Math.max(ns, 0), maxStart);
    if (Math.abs(ns - this.data.viewStart) < 0.001) return;

    this.setData({ viewStart: ns });
    this.drawChart();
    this.syncThumb();
  },

  onTouchEnd() {
    // 预留：如需惯性滑动可在此补充
  },

  // 点击进度条快速跳转
  onProgressTap(e) {
    const total = this.data.chartData.length;
    const visible = this.data.visibleCount;
    const maxStart = Math.max(0, total - visible);
    if (maxStart <= 0.01) return;
    wx.createSelectorQuery().select('.chart-progress').boundingClientRect((rect) => {
      if (!rect || !rect.width) return;
      const tapX = (e.detail && e.detail.x != null) ? e.detail.x : (rect.left + rect.width / 2);
      const ratio = Math.min(1, Math.max(0, (tapX - rect.left) / rect.width));
      this.setData({ viewStart: ratio * maxStart });
      this.refreshView(true);
    }).exec();
  },

  // 各指标汇总统计
  buildSummary(data) {
    if (!data.length) return [];
    const pick = (key) => data.map(i => i[key]).filter(v => v != null && v !== '');
    const avgOf = (arr, d) => arr.length ? (arr.reduce((a, b) => a + b, 0) / arr.length).toFixed(d) : '--';
    const maxOf = (arr, d) => arr.length ? Number(Math.max.apply(null, arr)).toFixed(d) : '--';
    const minOf = (arr, d) => arr.length ? Number(Math.min.apply(null, arr)).toFixed(d) : '--';

    const t = pick('temperature');
    const s = pick('steps');
    const sl = pick('sleepHours');
    const h = pick('heartRate');

    return [
      { key: 'temperature', name: '体温', icon: '🌡', avg: avgOf(t, 1), max: maxOf(t, 1), min: minOf(t, 1), unit: '℃' },
      { key: 'steps',       name: '步数', icon: '🚶', avg: avgOf(s, 0), max: maxOf(s, 0), min: minOf(s, 0), unit: '步' },
      { key: 'sleepHours',  name: '睡眠', icon: '🌙', avg: avgOf(sl, 1), max: maxOf(sl, 1), min: minOf(sl, 1), unit: 'h' },
      { key: 'heartRate',   name: '心率', icon: '❤', avg: avgOf(h, 0), max: maxOf(h, 0), min: minOf(h, 0), unit: '次/分' }
    ];
  },

  // hex 转 rgba，用于渐变填充
  alpha(hex, a) {
    const h = hex.replace('#', '');
    const r = parseInt(h.substring(0, 2), 16);
    const g = parseInt(h.substring(2, 4), 16);
    const b = parseInt(h.substring(4, 6), 16);
    return 'rgba(' + r + ',' + g + ',' + b + ',' + a + ')';
  },

  // 取得（并缓存）canvas 节点
  ensureCanvas(cb) {
    if (this.canvas && this.ctx) { cb(); return; }
    wx.createSelectorQuery()
      .select('#trendChart')
      .fields({ node: true, size: true })
      .exec((res) => {
        if (!res[0] || !res[0].node) return;
        this.canvas = res[0].node;
        this.ctx = this.canvas.getContext('2d');
        cb();
      });
  },

  // 绘制折线图（canvas 2d，视窗式）
  drawChart() {
    this.ensureCanvas(() => {
      const canvas = this.canvas;
      const ctx = this.ctx;
      const data = this.data.chartData;
      const type = this.data.chartType;
      const metric = METRICS[type] || METRICS.temperature;
      const width = this.data.canvasWidth;
      const height = this.data.canvasHeight;
      const total = data.length;
      const visible = Math.min(this.data.visibleCount, total);
      const viewStart = Math.min(Math.max(this.data.viewStart, 0), Math.max(0, total - visible));

      const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync();
      const dpr = info.pixelRatio || 2;
      canvas.width = width * dpr;
      canvas.height = height * dpr;
      ctx.setTransform(1, 0, 0, 1, 0, 0);
      ctx.scale(dpr, dpr);
      ctx.clearRect(0, 0, width, height);

      if (!total) {
        this.drawCenterText(ctx, width, height, '暂无数据');
        return;
      }

      const allValues = data.map(i => i[type]).filter(v => v != null && v !== '');
      if (!allValues.length) {
        this.drawCenterText(ctx, width, height, '该时间段暂无数据');
        return;
      }

      const chartW = width - PAD_L - PAD_R;
      const chartH = height - PAD_T - PAD_B;
      const stepX = visible > 1 ? chartW / (visible - 1) : 0;
      this.stepX = stepX || PER_DAY;

      const min = Math.min.apply(null, allValues);
      const max = Math.max.apply(null, allValues);
      const range = (max - min) || 1;
      const yMin = min - range * 0.25;
      const yMax = max + range * 0.25;

      const xAt = (i) => PAD_L + (i - viewStart) * stepX;
      const yAt = (v) => PAD_T + chartH * (1 - (v - yMin) / (yMax - yMin));

      // 网格线 + Y 轴刻度
      ctx.setLineDash([4, 4]);
      ctx.strokeStyle = '#E8ECEF';
      ctx.lineWidth = 1;
      for (let i = 0; i <= 4; i++) {
        const y = PAD_T + chartH * i / 4;
        ctx.beginPath();
        ctx.moveTo(PAD_L, y);
        ctx.lineTo(width - PAD_R, y);
        ctx.stroke();

        const val = yMax - (yMax - yMin) * i / 4;
        ctx.fillStyle = '#9AA5B1';
        ctx.font = '10px sans-serif';
        ctx.textAlign = 'right';
        ctx.textBaseline = 'middle';
        ctx.fillText(Number(val).toFixed(metric.digits), PAD_L - 8, y);
      }
      ctx.setLineDash([]);

      // 只绘制视窗内的数据（前后各多取一个点，保证边缘连线自然）
      const from = Math.max(0, Math.floor(viewStart) - 1);
      const to = Math.min(total - 1, Math.ceil(viewStart + visible) + 1);

      // 裁剪到绘图区，避免画到 Y 轴刻度上
      ctx.save();
      ctx.beginPath();
      ctx.rect(PAD_L, 0, chartW, height);
      ctx.clip();

      // 折线下方渐变填充
      let started = false;
      let lastX = PAD_L;
      const grad = ctx.createLinearGradient(0, PAD_T, 0, PAD_T + chartH);
      grad.addColorStop(0, this.alpha(metric.color, 0.26));
      grad.addColorStop(1, this.alpha(metric.color, 0.01));
      ctx.beginPath();
      for (let i = from; i <= to; i++) {
        const v = data[i][type];
        if (v == null || v === '') continue;
        const x = xAt(i), y = yAt(v);
        if (!started) { ctx.moveTo(x, y); started = true; }
        else ctx.lineTo(x, y);
        lastX = x;
      }
      if (started) {
        ctx.lineTo(lastX, PAD_T + chartH);
        ctx.lineTo(xAt(from), PAD_T + chartH);
        ctx.closePath();
        ctx.fillStyle = grad;
        ctx.fill();
      }

      // 折线
      ctx.beginPath();
      started = false;
      for (let i = from; i <= to; i++) {
        const v = data[i][type];
        if (v == null || v === '') continue;
        const x = xAt(i), y = yAt(v);
        if (!started) { ctx.moveTo(x, y); started = true; }
        else ctx.lineTo(x, y);
      }
      ctx.strokeStyle = metric.color;
      ctx.lineWidth = 2;
      ctx.lineJoin = 'round';
      ctx.lineCap = 'round';
      ctx.stroke();

      // 数据点 + X 轴日期
      for (let i = from; i <= to; i++) {
        const v = data[i][type];
        if (v == null || v === '') continue;
        const x = xAt(i), y = yAt(v);
        if (x < PAD_L - stepX || x > width - PAD_R + stepX) continue;

        ctx.beginPath();
        ctx.arc(x, y, 3.2, 0, Math.PI * 2);
        ctx.fillStyle = '#ffffff';
        ctx.fill();
        ctx.lineWidth = 2;
        ctx.strokeStyle = metric.color;
        ctx.stroke();

        const parts = String(data[i].recordDate || '').split(' ')[0].split('T')[0].split('-');
        const lb = parts.length === 3 ? (Number(parts[1]) + '/' + Number(parts[2])) : '';
        ctx.fillStyle = '#9AA5B1';
        ctx.font = '10px sans-serif';
        ctx.textAlign = 'center';
        ctx.textBaseline = 'top';
        ctx.fillText(lb, x, PAD_T + chartH + 10);
      }

      ctx.restore();
    });
  },

  drawCenterText(ctx, width, height, text) {
    ctx.fillStyle = '#B0BAC5';
    ctx.font = '12px sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.fillText(text, width / 2, height / 2);
  }
});
