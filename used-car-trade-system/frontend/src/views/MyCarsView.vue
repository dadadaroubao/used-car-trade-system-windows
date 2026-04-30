<script setup>
import { onMounted, ref } from 'vue'
import SectionPanel from '@/components/SectionPanel.vue'
import { carApi } from '@/api'
import { formatMileage, formatPrice, statusLabel } from '@/utils/format'

const cars = ref([])

async function loadCars() {
  cars.value = await carApi.mine()
}

onMounted(loadCars)
</script>

<template>
  <SectionPanel>
    <div class="section-heading">
      <div>
        <span class="eyebrow">Seller Console</span>
        <h2>我的车源</h2>
      </div>
      <span class="chip">仅允许修改自己发布且未成交的车辆</span>
    </div>

    <el-table v-if="cars.length" :data="cars" stripe>
      <el-table-column prop="title" label="车辆标题" min-width="220" />
      <el-table-column label="价格" width="140">
        <template #default="{ row }">{{ formatPrice(row.price) }}</template>
      </el-table-column>
      <el-table-column label="里程" width="140">
        <template #default="{ row }">{{ formatMileage(row.mileage) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">{{ statusLabel(row.status) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <div class="actions">
            <el-button type="warning" text @click="$router.push(`/cars/${row.id}`)">查看</el-button>
            <el-button v-if="row.canEdit" type="warning" @click="$router.push(`/cars/${row.id}/edit`)">编辑</el-button>
            <el-tag v-else type="info">{{ statusLabel(row.status) }}</el-tag>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <div v-else class="empty-box">你还没有发布车辆，先去新增一条车源。</div>
  </SectionPanel>
</template>

<style scoped>
.actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
</style>
