// pages/records/records.js 健康记录页（列表 + 折线图）
const app = getApp();
const request = require('../../utils/request');
const util = require('../../utils/util');

// 各指标的展示配置：颜色 / 小数位（与 pages/trend/trend.js 保持一致）
const METRICS = {
  temperature: { color: '#2E8B57', digits: 1 },
  steps:       { color: '#378ADD', digits: 0 },
  sleepHours:  { color: '#7F77DD', digits: 1 },
  heartRate:   { color: '#D4537E', digits: 0 }
};

Page({
  data: {
    statusBarHeight: 20,
    startDate: '',
    endDate: '',
    isAbnormal: '',
    type: '',
    pageNum: 1,
    pageSize: 15,
    total: 0,
    list: [],
    hasMore: true,
    chartData: [],
    chartType: 'temperature',
    canvasWidth: 335,
    canvasHeight: 200
  },

  onLoad() {
    const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync();
    this.setData({
      statusBarHeight: (info && info.statusBarHeight) || 20,
      // 默认展示最近 7 天（仅首次进入时设置，之后保留用户自己选定的范围）
      startDate: util.todayMinus(6),
      endDate: util.today()
    });
  },

  // 返回：有上一页则回退，否则回到首页
  goBack() {
    if (getCurrentPages().length > 1) {
      wx.navigateBack({ delta: 1 });
    } else {
      wx.switchTab({ url: '/pages/index/index' });
    }
  },

  onShow() {
    if (!app.checkLogin()) return;
    // 不再重置日期范围，保留用户在筛选区选定的开始/结束日期
    this.loadList(true);
  },

  /**
   * 开始日期变更：立即按新范围重新查询。
   * 修复 BUG-007：此前 onStartDate / onEndDate 只做了 setData，没有触发列表查询，
   * 导致用户改完日期后下方记录纹丝不动，误以为日期筛选无效。
   */
  onStartDate(e) {
    this.setData({ startDate: e.detail.value }, () => this.loadList(true));
  },

  onEndDate(e) {
    this.setData({ endDate: e.detail.value }, () => this.loadList(true));
  },

  onAbnormal(e) {
    this.setData({ isAbnormal: e.currentTarget.dataset.value }, () => this.loadList(true));
  },

  onChartType(e) {
    this.setData({ chartType: e.currentTarget.dataset.value }, () => this.drawChart());
  },

  /**
   * 加载列表（并同步刷新趋势图）
   * reset=true 时重置到第一页；日期筛选变更时一次性取回该范围内的全部记录，
   * 使用户选定开始/结束日期后能完整看到那几天的所有打卡记录。
   */
  loadList(reset) {
    const pageNum = reset ? 1 : this.data.pageNum;
    // 日期筛选场景：一次取全量（上限 500 条），确保范围内记录完整展示
    const pageSize = reset ? 500 : this.data.pageSize;
    const params = {
      pageNum,
      pageSize,
      startDate: this.data.startDate,
      endDate: this.data.endDate
    };
    if (this.data.isAbnormal) {
      params.isAbnormal = this.data.isAbnormal;
    }
    request.get('/record/page', params, false)
      .then((data) => {
        const raw = data.list || [];
        const items = raw.map((item) => ({
          ...item,
          recordDateStr: util.formatDate(item.recordDate)
        }));
        this.setData({
          list: reset ? items : this.data.list.concat(items),
          total: data.total,
          pageNum: data.pageNum,
          hasMore: (reset ? 0 : this.data.list.length) + items.length < data.total,
          // 趋势图与列表使用同一份数据，保证图表跟随所选日期范围
          chartData: reset ? raw : this.data.chartData.concat(raw)
        });
        this.drawChart();
      })
      .catch(() => {});
  },

  onLoadMore() {
    if (this.data.hasMore) {
      // 用 setData 回调确保 pageNum 已更新后再发起下一页请求
      this.setData({ pageNum: this.data.pageNum + 1 }, () => this.loadList(false));
    }
  },

  // 绘制折线图（canvas 2d）
  drawChart() {
    const query = wx.createSelectorQuery();
    query.select('#trendChart').fields({ node: true, size: true }).exec((res) => {
      if (!res[0] || !res[0].node) return;
      const canvas = res[0].node;
      const ctx = canvas.getContext('2d');
      const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync();
      const dpr = info.pixelRatio || 2;
      const width = res[0].width;
      const height = res[0].height;
      canvas.width = width * dpr;
      canvas.height = height * dpr;
      ctx.setTransform(1, 0, 0, 1, 0, 0);
      ctx.scale(dpr, dpr);
      ctx.clearRect(0, 0, width, height);

      // 列表接口按 RECORD_DATE DESC 降序返回，折线图需要按时间正序绘制，
      // 否则横轴会从新日期排到旧日期，与原「近 7 天」趋势图方向不一致。
      // 注意：iOS 不支持 new Date('2026-10-27') 这种带横线的格式（会得到 NaN），
      // 因此统一走 util.formatDate 归一化成 'YYYY-MM-DD' 字符串再比较。
      const data = this.data.chartData.slice().sort((a, b) => {
        const ta = util.formatDate(a.recordDate);
        const tb = util.formatDate(b.recordDate);
        return ta < tb ? -1 : (ta > tb ? 1 : 0);
      });
      const type = this.data.chartType;
      const metric = METRICS[type] || METRICS.temperature;
      if (!data.length) {
        this.drawCenterText(ctx, width, height, '暂无数据');
        return;
      }

      // 取值。
      // 修复 BUG-008：后端 Jackson 配置了 serializationInclusion=NON_NULL，
      // 数据库中 steps / sleep_hours / heart_rate 存在 NULL 时，
      // 序列化会直接省略整个字段，前端拿到的是 undefined 而不是 null。
      // Math.min(...values) 遇到 undefined 会返回 NaN，导致 Y 轴刻度全部显示 "NaN"、
      // 折线也画不出来。此处显式过滤掉所有非数值（含 undefined / null / 非数字字符串），
      // 缺失指标的点不参与绘制，也不会把整张图拖成 NaN。
      const points = [];
      data.forEach((item) => {
        const raw = item[type];
        const v = (raw === undefined || raw === null || raw === '') ? null : Number(raw);
        const label = util.formatDate(item.recordDate);
        const parts = label.split('-');
        points.push({
          value: (v === null || isNaN(v)) ? null : v,
          label: parts.length === 3 ? Number(parts[1]) + '/' + Number(parts[2]) : ''
        });
      });

      // 至少要有一个有效值才能确定 Y 轴范围
      const validValues = points.filter((p) => p.value !== null).map((p) => p.value);
      if (!validValues.length) {
        this.drawCenterText(ctx, width, height, '该指标暂无数据');
        return;
      }

      // 计算坐标
      const pad = 30;
      const chartW = width - pad * 2;
      const chartH = height - pad * 2;
      const min = Math.min.apply(null, validValues);
      const max = Math.max.apply(null, validValues);
      const range = (max - min) || 1;
      // 步数 / 睡眠 / 心率 都不可能为负，下界不应外推到负数区
      const yMin = min >= 0 ? Math.max(0, min - range * 0.2) : min - range * 0.2;
      const yMax = max + range * 0.2;

      const xAt = (i) => pad + chartW * (points.length > 1 ? i / (points.length - 1) : 0.5);
      const yAt = (v) => pad + chartH * (1 - (v - yMin) / (yMax - yMin || 1));

      // 网格线 + Y 轴刻度（按指标小数位格式化，步数不再显示成 8000.0）
      ctx.strokeStyle = '#eee';
      ctx.lineWidth = 1;
      for (let i = 0; i <= 4; i++) {
        const y = pad + chartH * i / 4;
        ctx.beginPath();
        ctx.moveTo(pad, y);
        ctx.lineTo(width - pad, y);
        ctx.stroke();
        const val = yMax - (yMax - yMin) * i / 4;
        ctx.fillStyle = '#999';
        ctx.font = '10px sans-serif';
        ctx.textAlign = 'right';
        ctx.fillText(Number(val).toFixed(metric.digits), pad - 6, y + 3);
      }

      // 折线：缺失指标的点处断开，不跨接（否则会出现「体温正常」却连到异常点的假象）
      ctx.strokeStyle = metric.color;
      ctx.lineWidth = 2;
      ctx.lineJoin = 'round';
      ctx.lineCap = 'round';
      ctx.beginPath();
      let started = false;
      points.forEach((p, i) => {
        if (p.value === null) {
          started = false;
          return;
        }
        const x = xAt(i), y = yAt(p.value);
        if (!started) { ctx.moveTo(x, y); started = true; }
        else ctx.lineTo(x, y);
      });
      ctx.stroke();

      // 数据点
      points.forEach((p, i) => {
        if (p.value === null) return;
        const x = xAt(i), y = yAt(p.value);
        ctx.beginPath();
        ctx.arc(x, y, 3, 0, Math.PI * 2);
        ctx.fillStyle = metric.color;
        ctx.fill();
      });

      // X 轴日期标签
      // 修复 BUG-008：此前这段标签循环被误写在「数据点」循环体内部，
      // 导致每个数据点都把全部标签重绘一遍，且末尾两个标签必然叠在一起。
      // 现在移到循环外，改为「首尾锚定 + 中间均分」，保证任意两个标签间距都足够。
      const maxLabels = 6;
      const n = points.length;
      const labelIdx = [];
      if (n <= maxLabels) {
        for (let i = 0; i < n; i++) labelIdx.push(i);
      } else {
        const gap = (n - 1) / (maxLabels - 1);
        for (let k = 0; k < maxLabels; k++) labelIdx.push(Math.round(k * gap));
      }
      labelIdx.forEach((i) => {
        const p = points[i];
        if (!p || !p.label) return;
        ctx.fillStyle = '#666';
        ctx.font = '10px sans-serif';
        ctx.textAlign = 'center';
        ctx.fillText(p.label, xAt(i), height - 10);
      });
    });
  },

  drawCenterText(ctx, width, height, text) {
    ctx.fillStyle = '#999';
    ctx.font = '12px sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText(text, width / 2, height / 2);
  },

  goCheckin() {
    wx.navigateTo({ url: '/pages/checkin/checkin' });
  }
});
