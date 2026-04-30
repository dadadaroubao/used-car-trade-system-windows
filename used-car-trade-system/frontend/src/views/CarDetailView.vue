<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import SectionPanel from '@/components/SectionPanel.vue'
import { analyticsApi, carApi, orderApi } from '@/api'
import { formatMileage, formatPrice, resolveAssetUrl, statusLabel } from '@/utils/format'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const detail = ref(null)
const inquiryMessage = ref('')
const prediction = ref(null)
const buying = ref(false)

const galleryImages = computed(() => {
  if (!detail.value) return []
  const images = detail.value.images || []
  if (images.length) return images
  return detail.value.coverImage ? [detail.value.coverImage] : []
})

const canCreateInquiry = computed(() => {
  return detail.value && authStore.isLoggedIn && !detail.value.isOwner && detail.value.status === 'ON_SALE'
})

async function loadDetail() {
  detail.value = await carApi.detail(route.params.id)
}

async function loadPrediction() {
  if (!detail.value) return
  prediction.value = await analyticsApi.predictPrice({
    brand: detail.value.brand,
    model: detail.value.model,
    regYear: detail.value.regYear,
    mileage: detail.value.mileage,
    gearbox: detail.value.gearbox,
    fuelType: detail.value.fuelType,
  })
}

async function createInquiry() {
  if (!authStore.isLoggedIn) {
    router.push('/login')
    return
  }
  try {
    await orderApi.createInquiry({ carId: detail.value.id, message: inquiryMessage.value })
    inquiryMessage.value = ''
    ElMessage.success('咨询单已创建，卖家可在线下联系你')
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function toggleFavorite() {
  if (!authStore.isLoggedIn) {
    router.push('/login')
    return
  }
  try {
    const result = await carApi.favoriteToggle(detail.value.id)
    detail.value.favorite = result.favorited
    ElMessage.success(result.favorited ? '已收藏' : '已取消收藏')
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function buyCar() {
  if (!authStore.isLoggedIn) {
    router.push('/login')
    return
  }
  buying.value = true
  try {
    await carApi.buy(detail.value.id)
    ElMessage.success('购买成功')
    await loadDetail()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    buying.value = false
  }
}

onMounted(async () => {
  await loadDetail()
  await loadPrediction()
})
</script>

<template>
  <div v-if="detail" class="detail-page">
    <SectionPanel>
      <div class="detail-grid">
        <div class="gallery">
          <img class="main-image" :src="resolveAssetUrl(galleryImages[0])" :alt="detail.title" />
          <div v-if="galleryImages.length > 1" class="thumbs">
            <img v-for="image in galleryImages" :key="image" :src="resolveAssetUrl(image)" :alt="detail.title" />
          </div>
        </div>

        <div class="meta">
          <span class="eyebrow">Vehicle Profile</span>
          <h1>{{ detail.title }}</h1>
          <div class="meta-row">
            <span class="chip">{{ statusLabel(detail.status) }}</span>
            <span class="info-badge">{{ detail.city }}</span>
            <span class="info-badge">{{ detail.color }}</span>
          </div>
          <strong class="price">{{ formatPrice(detail.price) }}</strong>
          <div class="specs">
            <div><span>上牌年份</span><strong>{{ detail.regYear }}</strong></div>
            <div><span>行驶里程</span><strong>{{ formatMileage(detail.mileage) }}</strong></div>
            <div><span>变速箱</span><strong>{{ detail.gearbox }}</strong></div>
            <div><span>燃油类型</span><strong>{{ detail.fuelType }}</strong></div>
          </div>
          <p class="desc">{{ detail.description }}</p>
          <div class="specs single-column">
            <div>
              <span>车况信息</span>
              <strong>{{ detail.conditionInfo || '暂无说明' }}</strong>
            </div>
            <div>
              <span>联系方式</span>
              <strong>{{ detail.contactPhone || detail.seller.phone }}</strong>
            </div>
          </div>
          <div class="seller-card">
            <div>
              <span class="eyebrow">Seller</span>
              <h3>{{ detail.seller.nickname }}</h3>
              <p class="muted">电话：{{ detail.seller.phone }}</p>
            </div>
            <el-button circle plain @click="toggleFavorite">{{ detail.favorite ? '♥' : '♡' }}</el-button>
          </div>
          <div class="action-row">
            <el-button v-if="detail.canEdit" type="warning" @click="$router.push(`/cars/${detail.id}/edit`)">编辑车辆</el-button>
            <el-button v-if="detail.canBuy" :loading="buying" type="danger" @click="buyCar">购买车辆</el-button>
            <el-tag v-else-if="detail.status === 'SOLD'" type="danger">已成交</el-tag>
          </div>
        </div>
      </div>
    </SectionPanel>

    <div class="detail-grid bottom">
      <SectionPanel>
        <div class="section-heading">
          <div>
            <span class="eyebrow">Inquiry Flow</span>
            <h2>立即咨询</h2>
          </div>
        </div>
        <el-input
          v-model="inquiryMessage"
          type="textarea"
          :rows="5"
          placeholder="请输入你关心的问题，例如：是否支持第三方检测、是否可议价、是否能当天过户等。"
        />
        <el-button
          type="warning"
          size="large"
          style="margin-top: 16px"
          :disabled="!canCreateInquiry"
          @click="createInquiry"
        >
          创建咨询单
        </el-button>
      </SectionPanel>

      <SectionPanel>
        <div class="section-heading">
          <div>
            <span class="eyebrow">Price Intelligence</span>
            <h2>参考估价</h2>
          </div>
        </div>
        <div v-if="prediction" class="prediction-card">
          <strong>{{ formatPrice(prediction.predictedPrice) }}</strong>
          <p class="muted">{{ prediction.basis }}</p>
          <div class="prediction-stats">
            <div>
              <span>置信度</span>
              <strong>{{ Number(prediction.confidence).toFixed(2) }}</strong>
            </div>
            <div>
              <span>样本量</span>
              <strong>{{ prediction.peers }}</strong>
            </div>
            <div>
              <span>来源</span>
              <strong>{{ prediction.source }}</strong>
            </div>
          </div>
        </div>
      </SectionPanel>
    </div>
  </div>
</template>

<style scoped>
.detail-page {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: 28px;
}

.gallery {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.main-image {
  width: 100%;
  height: 460px;
  object-fit: cover;
  border-radius: 24px;
}

.thumbs {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.thumbs img {
  width: 100%;
  height: 98px;
  object-fit: cover;
  border-radius: 16px;
}

.meta h1 {
  margin: 18px 0 10px;
  font-family: 'Noto Serif SC', serif;
  font-size: clamp(32px, 4vw, 48px);
}

.meta-row {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.price {
  display: block;
  margin: 22px 0;
  font-family: 'Bebas Neue', sans-serif;
  font-size: 64px;
  letter-spacing: 0.03em;
}

.specs {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.single-column {
  margin-top: 16px;
  grid-template-columns: 1fr;
}

.specs div,
.seller-card,
.prediction-card {
  padding: 18px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.04);
}

.specs span,
.prediction-stats span {
  color: var(--muted);
  font-size: 13px;
}

.specs strong,
.prediction-stats strong {
  display: block;
  margin-top: 8px;
}

.desc {
  margin: 18px 0 0;
  color: var(--muted);
  line-height: 1.85;
}

.seller-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 18px;
}

.action-row {
  display: flex;
  gap: 12px;
  margin-top: 18px;
}

.bottom {
  grid-template-columns: 1fr 1fr;
}

.prediction-card strong {
  display: block;
  margin-bottom: 12px;
  font-family: 'Bebas Neue', sans-serif;
  font-size: 58px;
}

.prediction-stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-top: 18px;
}

@media (max-width: 960px) {
  .detail-grid,
  .bottom {
    grid-template-columns: 1fr;
  }

  .main-image {
    height: 320px;
  }
}
</style>
