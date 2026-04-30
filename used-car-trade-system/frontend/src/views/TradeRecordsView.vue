<script setup>
import { onMounted, reactive, ref } from 'vue'
import SectionPanel from '@/components/SectionPanel.vue'
import { carApi } from '@/api'
import { formatDateTime, formatPrice, statusLabel } from '@/utils/format'

const loading = ref(false)
const records = ref([])
const pager = reactive({
  page: 1,
  pageSize: 10,
  total: 0,
})

async function loadRecords() {
  loading.value = true
  try {
    const data = await carApi.tradeRecords({ page: pager.page, pageSize: pager.pageSize })
    records.value = data.records
    pager.total = data.total
  } finally {
    loading.value = false
  }
}

onMounted(loadRecords)
</script>

<template>
  <SectionPanel>
    <div class="section-heading">
      <div>
        <span class="eyebrow">Trade Ledger</span>
        <h2>成交记录</h2>
      </div>
    </div>

    <el-table v-loading="loading" :data="records" stripe>
      <el-table-column prop="id" label="记录ID" width="100" />
      <el-table-column prop="carId" label="车辆ID" width="100" />
      <el-table-column prop="carTitle" label="车辆标题" min-width="220" />
      <el-table-column prop="brand" label="品牌" width="110" />
      <el-table-column prop="model" label="车型" width="120" />
      <el-table-column label="成交价" width="130">
        <template #default="{ row }">{{ formatPrice(row.dealPrice) }}</template>
      </el-table-column>
      <el-table-column prop="buyerUsername" label="买家" width="120" />
      <el-table-column prop="sellerUsername" label="卖家" width="120" />
      <el-table-column label="成交时间" min-width="180">
        <template #default="{ row }">{{ formatDateTime(row.dealTime) }}</template>
      </el-table-column>
      <el-table-column label="车辆状态" width="120">
        <template #default="{ row }">{{ statusLabel(row.carStatus) }}</template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        background
        layout="prev, pager, next, total"
        :current-page="pager.page"
        :page-size="pager.pageSize"
        :total="pager.total"
        @current-change="(page) => { pager.page = page; loadRecords() }"
      />
    </div>
  </SectionPanel>
</template>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}
</style>
