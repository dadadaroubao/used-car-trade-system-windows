<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import SectionPanel from '@/components/SectionPanel.vue'
import CarCard from '@/components/CarCard.vue'
import MetricTile from '@/components/MetricTile.vue'
import { analyticsApi, carApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { resolveAssetUrl } from '@/utils/format'

const router = useRouter()
const authStore = useAuthStore()
const loading = ref(false)
const cars = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(6)
const recommendations = ref([])
const dashboard = ref({ overview: { carCount: 0, userCount: 0, orderCount: 0 } })
const filters = reactive({
  keyword: '',
  brand: '',
  gearbox: '',
  fuelType: '',
  maxMileage: undefined,
  minPrice: undefined,
  maxPrice: undefined,
})

async function loadCars() {
  loading.value = true
  try {
    const response = await carApi.list({ ...filters, page: currentPage.value, pageSize: pageSize.value })
    cars.value = response.records
    total.value = response.total
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    loading.value = false
  }
}

function handleFilter() {
  currentPage.value = 1
  loadCars()
}

function resetFilters() {
  Object.assign(filters, {
    keyword: '',
    brand: '',
    gearbox: '',
    fuelType: '',
    maxMileage: undefined,
    minPrice: undefined,
    maxPrice: undefined,
  })
  currentPage.value = 1
  loadCars()
}

function handlePageChange(page) {
  currentPage.value = page
  loadCars()
}

async function loadDashboard() {
  dashboard.value = await analyticsApi.dashboard()
}

async function loadRecommendations() {
  if (!authStore.isLoggedIn) {
    recommendations.value = []
    return
  }
  try {
    recommendations.value = await analyticsApi.recommendations()
  } catch {
    recommendations.value = []
  }
}

async function toggleFavorite(car) {
  if (!authStore.isLoggedIn) {
    router.push('/login')
    return
  }
  try {
    const result = await carApi.favoriteToggle(car.id)
    ElMessage.success(result.favorited ? '已加入收藏' : '已取消收藏')
    await Promise.all([loadCars(), loadRecommendations()])
  } catch (error) {
    ElMessage.error(error.message)
  }
}

onMounted(async () => {
  await Promise.all([loadCars(), loadDashboard(), loadRecommendations()])
})
</script>

<template>
  <div class="home-page">
    <section class="hero fade-in">
      <div class="hero-copy">
        <span class="eyebrow">Spark Driven Transaction Lab</span>
        <h1>让二手车交易更透明，也让数据真正参与成交。</h1>
        <p>
          这套系统把车源发布、审核、咨询、收藏、价格预测和可视化分析放到同一条业务链路里，
          用 Spark 批处理把“演示系统”拉回到“有数据逻辑的系统”。
        </p>
        <div class="hero-actions">
          <el-button type="warning" size="large" @click="$router.push('/publish')">发布车辆</el-button>
          <el-button size="large" plain @click="$router.push('/analytics')">查看分析大屏</el-button>
        </div>
      </div>
    </section>

    <div class="metric-grid">
      <MetricTile label="Cars Online" :value="dashboard.overview.carCount" note="当前可浏览的公开车源" />
      <MetricTile label="Platform Users" :value="dashboard.overview.userCount" note="系统内注册用户数量" />
      <MetricTile label="Inquiry Orders" :value="dashboard.overview.orderCount" note="已创建的咨询单数量" />
      <MetricTile label="Spark Loop" value="ETL · ML · Analytics" note="清洗、训练、回写、展示一体化" />
    </div>

    <div class="home-grid">
      <SectionPanel>
        <div class="section-heading">
          <div>
            <span class="eyebrow">Vehicle Explorer</span>
            <h2>车源大厅</h2>
          </div>
          <span class="muted">共 {{ total }} 台车源</span>
        </div>
        <el-form class="filter-grid" :model="filters" label-position="top">
          <el-form-item label="关键词">
            <el-input v-model="filters.keyword" placeholder="品牌 / 车型 / 标题" />
          </el-form-item>
          <el-form-item label="品牌">
            <el-input v-model="filters.brand" placeholder="如：本田、特斯拉" />
          </el-form-item>
          <el-form-item label="变速箱">
            <el-select v-model="filters.gearbox" clearable placeholder="全部">
              <el-option label="自动" value="自动" />
              <el-option label="手动" value="手动" />
            </el-select>
          </el-form-item>
          <el-form-item label="燃油类型">
            <el-select v-model="filters.fuelType" clearable placeholder="全部">
              <el-option label="汽油" value="汽油" />
              <el-option label="混动" value="混动" />
              <el-option label="纯电" value="纯电" />
            </el-select>
          </el-form-item>
          <el-form-item label="最高里程">
            <el-input-number v-model="filters.maxMileage" :min="0" :step="10000" controls-position="right" />
          </el-form-item>
          <el-form-item label="最低价格">
            <el-input-number v-model="filters.minPrice" :min="0" :step="10000" controls-position="right" />
          </el-form-item>
          <el-form-item label="最高价格">
            <el-input-number v-model="filters.maxPrice" :min="0" :step="10000" controls-position="right" />
          </el-form-item>
          <el-form-item class="filter-actions">
            <el-button type="warning" @click="handleFilter">筛选车源</el-button>
            <el-button plain @click="resetFilters">重置</el-button>
          </el-form-item>
        </el-form>

        <div v-loading="loading" class="card-grid">
          <CarCard
            v-for="car in cars"
            :key="car.id"
            :car="car"
            @view="$router.push(`/cars/${car.id}`)"
            @favorite="toggleFavorite"
          />
        </div>
        <div v-if="!cars.length && !loading" class="empty-box">当前筛选条件下暂无车源。</div>
        <div v-if="total > pageSize" class="list-pagination">
          <el-pagination
            background
            layout="total, prev, pager, next"
            :total="total"
            :page-size="pageSize"
            :current-page="currentPage"
            @current-change="handlePageChange"
          />
        </div>
      </SectionPanel>

      <SectionPanel>
        <div class="section-heading">
          <div>
            <span class="eyebrow">Recommended</span>
            <h2>推荐看板</h2>
          </div>
          <span class="chip">{{ authStore.isLoggedIn ? '已登录' : '登录后可见' }}</span>
        </div>
        <div v-if="recommendations.length" class="recommend-list">
          <article v-for="item in recommendations" :key="item.id" class="recommend-card">
            <img :src="resolveAssetUrl(item.coverImage)" :alt="item.title" />
            <div>
              <strong>{{ item.title }}</strong>
              <p class="muted">{{ item.reason }}</p>
              <el-button type="warning" text @click="$router.push(`/cars/${item.id}`)">查看车源</el-button>
            </div>
          </article>
        </div>
        <div v-else class="empty-box">
          登录后将根据浏览和收藏行为给出 Spark 推荐结果，未登录时默认展示最新上架车源逻辑。
        </div>
      </SectionPanel>
    </div>
  </div>
</template>

<style scoped>
.home-page {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.hero {
  margin-top: 10px;
}

.hero-copy {
  padding: 36px 0 12px;
  max-width: 720px;
}

.hero-copy h1 {
  margin: 18px 0 16px;
  font-family: 'Noto Serif SC', serif;
  font-size: clamp(34px, 5vw, 66px);
  line-height: 1.12;
  letter-spacing: 0.03em;
}

.hero-copy p {
  max-width: 720px;
  color: var(--muted);
  font-size: 16px;
  line-height: 1.9;
}

.hero-actions {
  display: flex;
  gap: 14px;
  margin-top: 26px;
}

.home-grid {
  display: grid;
  grid-template-columns: minmax(0, 2.2fr) minmax(320px, 0.9fr);
  gap: 24px;
}

.filter-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 0 16px;
  margin-bottom: 24px;
}

.filter-actions {
  display: flex;
  align-items: end;
}

.list-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 28px;
}

.recommend-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.recommend-card {
  display: grid;
  grid-template-columns: 110px minmax(0, 1fr);
  gap: 14px;
  align-items: center;
  padding: 14px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.04);
}

.recommend-card img {
  width: 100%;
  height: 88px;
  object-fit: cover;
  border-radius: 16px;
}

.recommend-card strong {
  display: block;
  margin-bottom: 6px;
}

@media (max-width: 1100px) {
  .home-grid {
    grid-template-columns: 1fr;
  }

  .filter-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .filter-grid {
    grid-template-columns: 1fr;
  }

  .hero-actions {
    flex-direction: column;
  }

  .list-pagination {
    justify-content: center;
  }
}
</style>
