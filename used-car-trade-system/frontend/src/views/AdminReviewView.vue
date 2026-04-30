<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import SectionPanel from '@/components/SectionPanel.vue'
import { adminApi } from '@/api'
import { formatPrice, resolveAssetUrl } from '@/utils/format'

const cars = ref([])
const comments = reactive({})

async function loadPending() {
  cars.value = await adminApi.pendingCars()
}

async function review(carId, approved) {
  try {
    await adminApi.reviewCar(carId, {
      approved,
      comment: comments[carId] || (approved ? '资料完整，审核通过' : '请补充车况信息与图片'),
    })
    ElMessage.success(approved ? '已通过审核' : '已驳回')
    await loadPending()
  } catch (error) {
    ElMessage.error(error.message)
  }
}

onMounted(loadPending)
</script>

<template>
  <SectionPanel>
    <div class="section-heading">
      <div>
        <span class="eyebrow">Admin Moderation</span>
        <h2>待审核车源</h2>
      </div>
      <span class="chip">管理员审核发布内容</span>
    </div>
    <div v-if="cars.length" class="review-list">
      <article v-for="car in cars" :key="car.id" class="review-card">
        <img :src="resolveAssetUrl(car.coverImage)" :alt="car.title" />
        <div>
          <strong>{{ car.title }}</strong>
          <p class="muted">{{ car.seller.nickname }} · {{ car.seller.phone }}</p>
          <p>{{ formatPrice(car.price) }} · {{ car.brand }} {{ car.model }}</p>
          <el-input v-model="comments[car.id]" type="textarea" :rows="3" placeholder="填写审核意见" />
          <div class="review-actions">
            <el-button type="warning" @click="review(car.id, true)">通过</el-button>
            <el-button type="danger" plain @click="review(car.id, false)">驳回</el-button>
          </div>
        </div>
      </article>
    </div>
    <div v-else class="empty-box">暂无待审核车源，后台审核队列已清空。</div>
  </SectionPanel>
</template>

<style scoped>
.review-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.review-card {
  display: grid;
  grid-template-columns: 180px 1fr;
  gap: 18px;
  padding: 18px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.04);
}

.review-card img {
  width: 100%;
  height: 140px;
  object-fit: cover;
  border-radius: 16px;
}

.review-actions {
  display: flex;
  gap: 10px;
  margin-top: 14px;
}

@media (max-width: 760px) {
  .review-card {
    grid-template-columns: 1fr;
  }
}
</style>
