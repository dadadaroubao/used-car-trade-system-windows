<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import SectionPanel from '@/components/SectionPanel.vue'
import MetricTile from '@/components/MetricTile.vue'
import { analyticsApi } from '@/api'

const brandRef = ref()
const priceRef = ref()
const trendRef = ref()
const scatterRef = ref()
const cityRef = ref()
const fuelRef = ref()
const gearboxRef = ref()

const dashboard = ref({
  overview: {
    carCount: 0,
    userCount: 0,
    orderCount: 0,
    avgPrice: 0,
    avgMileage: 0,
    topBrand: '--',
    topCity: '--',
  },
  brandDistribution: [],
  priceDistribution: [],
  yearTrend: [],
  mileageScatter: [],
  cityDistribution: [],
  fuelDistribution: [],
  gearboxDistribution: [],
  brandPriceRanking: [],
})

const prediction = ref(null)
const charts = []
const resizeHandlers = []

const predictForm = reactive({
  brand: '本田',
  model: '雅阁',
  regYear: 2019,
  mileage: 68000,
  gearbox: '自动',
  fuelType: '燃油',
})

const insightChips = computed(() => {
  const overview = dashboard.value.overview || {}
  return [
    `热销品牌 ${overview.topBrand || '--'}`,
    `活跃城市 ${overview.topCity || '--'}`,
    `平均车龄 ${latestYearGap.value} 年`,
    `均价 ${formatCurrency(overview.avgPrice)}`,
  ]
})

const latestYearGap = computed(() => {
  const labels = dashboard.value.yearTrend.map((item) => Number(item.label)).filter((value) => !Number.isNaN(value))
  if (!labels.length) return '--'
  const newestYear = Math.max(...labels)
  return Math.max(0, new Date().getFullYear() - newestYear)
})

const rankingCards = computed(() => {
  return dashboard.value.brandPriceRanking.map((item, index) => ({
    rank: index + 1,
    label: item.label,
    avgPrice: item.value,
    count: item.count,
  }))
})

function formatCurrency(value) {
  if (value === null || value === undefined || value === '') return '--'
  return `￥${Number(value).toLocaleString('zh-CN', { maximumFractionDigits: 0 })}`
}

function formatMileage(value) {
  if (value === null || value === undefined || value === '') return '--'
  return `${Number(value).toLocaleString('zh-CN')} km`
}

function formatPredictionSource(source) {
  const sourceMap = {
    spark_mllib: 'Spark MLlib',
    SPARK_MLLIB: 'Spark MLlib',
    spark_mllib_batch: 'Spark MLlib 批处理',
    fallback: '规则估算',
    FALLBACK: '规则估算',
  }
  if (!source) return '--'
  return sourceMap[source] || String(source).replace(/[_-]+/g, ' ')
}

function registerChart(el, option) {
  if (!el) return
  const chart = echarts.init(el)
  chart.setOption(option)
  const resize = () => chart.resize()
  window.addEventListener('resize', resize)
  charts.push(chart)
  resizeHandlers.push(resize)
}

function clearCharts() {
  while (resizeHandlers.length) {
    const resize = resizeHandlers.pop()
    window.removeEventListener('resize', resize)
  }
  while (charts.length) {
    charts.pop().dispose()
  }
}

function buildCharts() {
  clearCharts()

  registerChart(brandRef.value, {
    tooltip: { trigger: 'item' },
    legend: {
      bottom: 0,
      icon: 'circle',
      textStyle: { color: '#c8c0b6' },
    },
    series: [{
      type: 'pie',
      radius: ['28%', '72%'],
      center: ['50%', '46%'],
      roseType: 'area',
      itemStyle: {
        borderRadius: 10,
        borderColor: 'rgba(15, 20, 24, 0.9)',
        borderWidth: 2,
      },
      label: {
        color: '#f3efe6',
        formatter: '{b}\n{d}%',
      },
      data: dashboard.value.brandDistribution.map((item) => ({
        name: item.label,
        value: item.value,
      })),
    }],
  })

  registerChart(priceRef.value, {
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: dashboard.value.priceDistribution.map((item) => item.label),
      axisLabel: { color: '#c8c0b6', interval: 0, rotate: 16 },
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.12)' } },
    },
    yAxis: {
      type: 'value',
      axisLabel: { color: '#c8c0b6' },
      splitLine: { lineStyle: { color: 'rgba(255,255,255,0.08)' } },
    },
    grid: { left: 42, right: 18, top: 24, bottom: 52 },
    series: [{
      type: 'bar',
      barWidth: 28,
      data: dashboard.value.priceDistribution.map((item) => item.value),
      itemStyle: {
        borderRadius: [12, 12, 0, 0],
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#ffd27b' },
          { offset: 1, color: '#ff8c55' },
        ]),
      },
    }],
  })

  registerChart(cityRef.value, {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 72, right: 20, top: 18, bottom: 18 },
    xAxis: {
      type: 'value',
      axisLabel: { color: '#c8c0b6' },
      splitLine: { lineStyle: { color: 'rgba(255,255,255,0.08)' } },
    },
    yAxis: {
      type: 'category',
      axisLabel: { color: '#f3efe6' },
      data: [...dashboard.value.cityDistribution].reverse().map((item) => item.label),
    },
    series: [{
      type: 'bar',
      data: [...dashboard.value.cityDistribution].reverse().map((item) => item.value),
      barWidth: 16,
      itemStyle: {
        borderRadius: 999,
        color: '#87d3a4',
      },
    }],
  })

  registerChart(trendRef.value, {
    tooltip: { trigger: 'axis' },
    legend: {
      top: 0,
      textStyle: { color: '#c8c0b6' },
    },
    grid: { left: 46, right: 54, top: 44, bottom: 34 },
    xAxis: {
      type: 'category',
      data: dashboard.value.yearTrend.map((item) => item.label),
      axisLabel: { color: '#c8c0b6' },
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.12)' } },
    },
    yAxis: [
      {
        type: 'value',
        name: '车源数',
        axisLabel: { color: '#c8c0b6' },
        splitLine: { lineStyle: { color: 'rgba(255,255,255,0.08)' } },
      },
      {
        type: 'value',
        name: '均价',
        axisLabel: {
          color: '#c8c0b6',
          formatter: (value) => `${Math.round(value / 10000)}万`,
        },
      },
    ],
    series: [
      {
        name: '车源数',
        type: 'bar',
        barWidth: 22,
        data: dashboard.value.yearTrend.map((item) => item.value),
        itemStyle: {
          borderRadius: [8, 8, 0, 0],
          color: 'rgba(135, 211, 164, 0.82)',
        },
      },
      {
        name: '平均价格',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        symbolSize: 10,
        data: dashboard.value.yearTrend.map((item) => item.avgPrice || 0),
        lineStyle: { color: '#ff8c55', width: 3 },
        itemStyle: { color: '#ff8c55' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(255, 140, 85, 0.35)' },
            { offset: 1, color: 'rgba(255, 140, 85, 0.02)' },
          ]),
        },
      },
    ],
  })

  registerChart(fuelRef.value, {
    tooltip: { trigger: 'item' },
    legend: {
      bottom: 0,
      textStyle: { color: '#c8c0b6' },
    },
    series: [{
      type: 'pie',
      radius: ['44%', '72%'],
      center: ['50%', '44%'],
      itemStyle: {
        borderColor: 'rgba(15, 20, 24, 0.9)',
        borderWidth: 2,
      },
      label: {
        color: '#f3efe6',
        formatter: '{b}\n{d}%',
      },
      data: dashboard.value.fuelDistribution.map((item) => ({
        name: item.label,
        value: item.value,
      })),
    }],
  })

  registerChart(gearboxRef.value, {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 18, right: 18, top: 24, bottom: 42 },
    xAxis: {
      type: 'category',
      data: dashboard.value.gearboxDistribution.map((item) => item.label),
      axisLabel: { color: '#c8c0b6' },
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.12)' } },
    },
    yAxis: {
      type: 'value',
      axisLabel: { color: '#c8c0b6' },
      splitLine: { lineStyle: { color: 'rgba(255,255,255,0.08)' } },
    },
    series: [{
      type: 'bar',
      data: dashboard.value.gearboxDistribution.map((item) => item.value),
      barWidth: 34,
      itemStyle: {
        borderRadius: [10, 10, 0, 0],
        color: '#8aa8ff',
      },
    }],
  })

  registerChart(scatterRef.value, {
    tooltip: {
      formatter(params) {
        return [
          `<strong>${params.value[2]}</strong>`,
          `品牌：${params.value[3]}`,
          `城市：${params.value[4]}`,
          `能源：${params.value[5]}`,
          `里程：${formatMileage(params.value[0])}`,
          `价格：${formatCurrency(params.value[1])}`,
        ].join('<br/>')
      },
    },
    grid: { left: 54, right: 28, top: 28, bottom: 44 },
    xAxis: {
      type: 'value',
      name: '里程 (km)',
      nameTextStyle: { color: '#c8c0b6' },
      axisLabel: { color: '#c8c0b6' },
      splitLine: { lineStyle: { color: 'rgba(255,255,255,0.08)' } },
    },
    yAxis: {
      type: 'value',
      name: '价格 (元)',
      nameTextStyle: { color: '#c8c0b6' },
      axisLabel: {
        color: '#c8c0b6',
        formatter: (value) => `${Math.round(value / 10000)}万`,
      },
      splitLine: { lineStyle: { color: 'rgba(255,255,255,0.08)' } },
    },
    visualMap: {
      type: 'continuous',
      min: 0,
      max: Math.max(...dashboard.value.mileageScatter.map((item) => Number(item.price) || 0), 1),
      dimension: 1,
      right: 0,
      top: 'middle',
      text: ['高价', '低价'],
      textStyle: { color: '#c8c0b6' },
      calculable: true,
      inRange: {
        color: ['#87d3a4', '#f0b45f', '#ff7f45'],
      },
    },
    series: [{
      type: 'scatter',
      symbolSize(params) {
        return Math.max(10, Math.min(28, Number(params[1]) / 12000))
      },
      data: dashboard.value.mileageScatter.map((item) => ([
        item.mileage,
        item.price,
        item.name,
        item.brand,
        item.city,
        item.fuelType,
      ])),
    }],
  })
}

async function loadDashboard() {
  dashboard.value = await analyticsApi.dashboard()
  await nextTick()
  buildCharts()
}

async function predict() {
  try {
    prediction.value = await analyticsApi.predictPrice(predictForm)
  } catch (error) {
    ElMessage.error(error.message)
  }
}

onMounted(async () => {
  await loadDashboard()
  await predict()
})

onBeforeUnmount(() => {
  clearCharts()
})
</script>

<template>
  <div class="analytics-page">
    <SectionPanel class="hero-panel">
      <div class="hero-shell">
        <div class="hero-copy">
          <span class="eyebrow">Smart Analytics Center</span>
          <h1>二手车智能分析看板</h1>
          <p class="muted hero-text">
            将平台在售车源、Spark 离线分析结果与价格预测能力整合为一个实时观察面板，
            用于快速查看市场结构、价格分层、年份变化与城市分布。
          </p>
          <div class="chip-row">
            <span v-for="chip in insightChips" :key="chip" class="chip">{{ chip }}</span>
          </div>
        </div>

        <div class="hero-metrics">
          <div class="hero-stat">
            <span>平均挂牌价</span>
            <strong>{{ formatCurrency(dashboard.overview.avgPrice) }}</strong>
          </div>
          <div class="hero-stat">
            <span>平均里程</span>
            <strong>{{ formatMileage(dashboard.overview.avgMileage) }}</strong>
          </div>
        </div>
      </div>
    </SectionPanel>

    <div class="metric-grid analytics-metrics">
      <MetricTile label="在售车源" :value="dashboard.overview.carCount" note="当前参与分析的在售车辆总数" />
      <MetricTile label="注册用户" :value="dashboard.overview.userCount" note="平台累计注册用户规模" />
      <MetricTile label="询价线索" :value="dashboard.overview.orderCount" note="全站询价与交易线索数量" />
      <MetricTile label="热销品牌" :value="dashboard.overview.topBrand || '--'" note="当前车源占比最高的品牌" />
      <MetricTile label="活跃城市" :value="dashboard.overview.topCity || '--'" note="当前在售车源最集中的城市" />
      <MetricTile label="分析链路" value="采集 → ETL → Spark → Vue" note="离线统计与前端展示一体化串联" />
    </div>

    <div class="analytics-grid top-grid">
      <SectionPanel>
        <div class="section-heading compact">
          <div>
            <span class="eyebrow">Brand Structure</span>
            <h2>品牌结构</h2>
          </div>
        </div>
        <div class="chart-box" ref="brandRef" />
      </SectionPanel>

      <SectionPanel>
        <div class="section-heading compact">
          <div>
            <span class="eyebrow">Price Bucket</span>
            <h2>价格区间分布</h2>
          </div>
        </div>
        <div class="chart-box" ref="priceRef" />
      </SectionPanel>

      <SectionPanel>
        <div class="section-heading compact">
          <div>
            <span class="eyebrow">City Ranking</span>
            <h2>城市车源排行</h2>
          </div>
        </div>
        <div class="chart-box city-box" ref="cityRef" />
      </SectionPanel>
    </div>

    <div class="analytics-grid middle-grid">
      <SectionPanel class="trend-panel">
        <div class="section-heading compact">
          <div>
            <span class="eyebrow">Year and Price</span>
            <h2>年份趋势与均价变化</h2>
          </div>
        </div>
        <div class="chart-box trend-box" ref="trendRef" />
      </SectionPanel>

      <SectionPanel>
        <div class="section-heading compact">
          <div>
            <span class="eyebrow">Fuel Mix</span>
            <h2>能源结构</h2>
          </div>
        </div>
        <div class="chart-box" ref="fuelRef" />
      </SectionPanel>

      <SectionPanel>
        <div class="section-heading compact">
          <div>
            <span class="eyebrow">Gearbox Split</span>
            <h2>变速箱分布</h2>
          </div>
        </div>
        <div class="chart-box" ref="gearboxRef" />
      </SectionPanel>
    </div>

    <div class="analytics-grid bottom-grid">
      <SectionPanel class="scatter-panel">
        <div class="section-heading compact">
          <div>
            <span class="eyebrow">Mileage vs Price</span>
            <h2>里程与价格散点图</h2>
          </div>
        </div>
        <div class="chart-box scatter-box" ref="scatterRef" />
      </SectionPanel>

      <SectionPanel>
        <div class="section-heading compact">
          <div>
            <span class="eyebrow">Premium Ranking</span>
            <h2>品牌平均价格榜</h2>
          </div>
        </div>
        <div class="ranking-list">
          <article v-for="item in rankingCards" :key="item.label" class="ranking-card">
            <div class="ranking-head">
              <span class="ranking-index">0{{ item.rank }}</span>
              <strong>{{ item.label }}</strong>
            </div>
            <div class="ranking-meta">
              <span>平均价格</span>
              <strong>{{ formatCurrency(item.avgPrice) }}</strong>
            </div>
            <p class="muted">样本数量 {{ item.count }} 台</p>
          </article>
        </div>
      </SectionPanel>
    </div>

    <div class="analytics-grid action-grid">
      <SectionPanel>
        <div class="section-heading">
          <div>
            <span class="eyebrow">Prediction Tool</span>
            <h2>价格预测</h2>
          </div>
        </div>
        <el-form label-position="top" class="predict-form">
          <el-form-item label="品牌"><el-input v-model="predictForm.brand" /></el-form-item>
          <el-form-item label="车型"><el-input v-model="predictForm.model" /></el-form-item>
          <el-form-item label="上牌年份"><el-input-number v-model="predictForm.regYear" :min="2005" :max="2026" /></el-form-item>
          <el-form-item label="里程"><el-input-number v-model="predictForm.mileage" :min="0" :step="10000" /></el-form-item>
          <el-form-item label="变速箱"><el-input v-model="predictForm.gearbox" /></el-form-item>
          <el-form-item label="燃料类型"><el-input v-model="predictForm.fuelType" /></el-form-item>
          <el-button type="warning" @click="predict">重新预测</el-button>
        </el-form>
      </SectionPanel>

      <SectionPanel>
        <div class="section-heading">
          <div>
            <span class="eyebrow">Prediction Result</span>
            <h2>结果解读</h2>
          </div>
        </div>
        <div v-if="prediction" class="prediction-box">
          <strong class="prediction-price">{{ formatCurrency(prediction.predictedPrice) }}</strong>
          <p class="muted">{{ prediction.basis }}</p>
          <div class="predict-stats">
            <div>
              <span>置信度</span>
              <strong class="predict-stat-value">{{ Number(prediction.confidence).toFixed(2) }}</strong>
            </div>
            <div>
              <span>参考样本</span>
              <strong class="predict-stat-value">{{ prediction.peers }}</strong>
            </div>
            <div>
              <span>模型来源</span>
              <strong class="predict-stat-value predict-stat-text">{{ formatPredictionSource(prediction.source) }}</strong>
            </div>
          </div>
        </div>
      </SectionPanel>
    </div>
  </div>
</template>

<style scoped>
.analytics-page {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.hero-panel :deep(.panel-inner) {
  padding: 0;
}

.hero-shell {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) minmax(280px, 0.9fr);
  gap: 24px;
  padding: 32px;
  background:
    radial-gradient(circle at top right, rgba(240, 180, 95, 0.2), transparent 28%),
    linear-gradient(120deg, rgba(255, 255, 255, 0.05), rgba(255, 255, 255, 0.01));
}

.hero-copy h1 {
  margin: 10px 0 12px;
  font-family: 'Bebas Neue', sans-serif;
  font-weight: 400;
  font-size: clamp(40px, 6vw, 68px);
  line-height: 0.94;
  letter-spacing: 0.05em;
}

.hero-text {
  max-width: 760px;
  font-size: 15px;
  line-height: 1.8;
}

.chip-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 20px;
}

.hero-metrics {
  display: grid;
  gap: 14px;
  align-content: center;
}

.hero-stat {
  padding: 20px 22px;
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  background: rgba(8, 12, 17, 0.34);
}

.hero-stat span {
  display: block;
  margin-bottom: 8px;
  color: var(--muted);
}

.hero-stat strong {
  display: block;
  font-family: 'Bebas Neue', sans-serif;
  font-size: clamp(34px, 5vw, 54px);
  line-height: 0.95;
  letter-spacing: 0.04em;
}

.analytics-metrics {
  grid-template-columns: repeat(6, minmax(0, 1fr));
}

.analytics-grid {
  display: grid;
  gap: 24px;
}

.top-grid {
  grid-template-columns: 1.1fr 1fr 0.95fr;
}

.middle-grid {
  grid-template-columns: 1.35fr 0.85fr 0.85fr;
}

.bottom-grid {
  grid-template-columns: 1.45fr 0.75fr;
}

.action-grid {
  grid-template-columns: minmax(0, 1.1fr) minmax(340px, 0.9fr);
}

.compact {
  margin-bottom: 12px;
}

.chart-box {
  min-height: 320px;
}

.trend-box,
.scatter-box {
  min-height: 400px;
}

.city-box {
  min-height: 320px;
}

.ranking-list {
  display: grid;
  gap: 12px;
}

.ranking-card {
  padding: 16px 18px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.035);
  border: 1px solid rgba(255, 255, 255, 0.06);
}

.ranking-head,
.ranking-meta {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  align-items: baseline;
}

.ranking-head strong,
.ranking-meta strong {
  font-size: 18px;
}

.ranking-index {
  font-family: 'Bebas Neue', sans-serif;
  font-size: 28px;
  color: var(--accent);
  letter-spacing: 0.06em;
}

.ranking-card p {
  margin: 8px 0 0;
}

.predict-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

.prediction-price {
  display: block;
  margin: 16px 0 12px;
  font-family: 'Bebas Neue', sans-serif;
  font-size: clamp(44px, 8vw, 64px);
  line-height: 0.95;
  letter-spacing: 0.03em;
}

.predict-stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.predict-stats div {
  min-width: 0;
  padding: 16px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.04);
}

.predict-stats span {
  display: block;
  color: var(--muted);
  margin-bottom: 6px;
}

.predict-stat-value {
  display: block;
  min-width: 0;
  font-family: 'Bebas Neue', sans-serif;
  font-size: clamp(38px, 5.2vw, 64px);
  line-height: 0.95;
  letter-spacing: 0.03em;
  overflow-wrap: anywhere;
}

.predict-stat-text {
  font-size: clamp(22px, 3vw, 36px);
  line-height: 1.02;
  word-break: break-word;
}

@media (max-width: 1440px) {
  .analytics-metrics {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .top-grid,
  .middle-grid,
  .bottom-grid,
  .action-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .trend-panel,
  .scatter-panel {
    grid-column: span 2;
  }
}

@media (max-width: 960px) {
  .hero-shell,
  .analytics-metrics,
  .top-grid,
  .middle-grid,
  .bottom-grid,
  .action-grid,
  .predict-form,
  .predict-stats {
    grid-template-columns: 1fr;
  }

  .trend-panel,
  .scatter-panel {
    grid-column: auto;
  }
}
</style>
