<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import SectionPanel from '@/components/SectionPanel.vue'
import CarCard from '@/components/CarCard.vue'
import { carApi } from '@/api'

const router = useRouter()
const cars = ref([])

async function loadFavorites() {
  cars.value = await carApi.favorites()
}

async function toggleFavorite(car) {
  try {
    await carApi.favoriteToggle(car.id)
    ElMessage.success('收藏状态已更新')
    await loadFavorites()
  } catch (error) {
    ElMessage.error(error.message)
  }
}

onMounted(loadFavorites)
</script>

<template>
  <SectionPanel>
    <div class="section-heading">
      <div>
        <span class="eyebrow">Saved Cars</span>
        <h2>我的收藏</h2>
      </div>
    </div>
    <div v-if="cars.length" class="card-grid">
      <CarCard
        v-for="car in cars"
        :key="car.id"
        :car="car"
        @view="router.push(`/cars/${car.id}`)"
        @favorite="toggleFavorite"
      />
    </div>
    <div v-else class="empty-box">暂时还没有收藏记录，可以先去车源大厅逛一逛。</div>
  </SectionPanel>
</template>
