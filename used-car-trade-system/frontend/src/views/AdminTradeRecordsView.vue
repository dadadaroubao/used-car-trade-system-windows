<script setup>
import { onMounted, reactive, ref } from 'vue'
import SectionPanel from '@/components/SectionPanel.vue'
import { adminApi } from '@/api'
import { formatDateTime, formatPrice, statusLabel } from '@/utils/format'

const loading = ref(false)
const records = ref([])
const filters = reactive({
  buyerKeyword: '',
  sellerKeyword: '',
  brand: '',
  dateRange: [],
})
const pager = reactive({
  page: 1,
  pageSize: 10,
  total: 0,
})

async function loadRecords() {
  loading.value = true
  try {
    const params = {
      page: pager.page,
      pageSize: pager.pageSize,
      buyerKeyword: filters.buyerKeyword || undefined,
      sellerKeyword: filters.sellerKeyword || undefined,
      brand: filters.brand || undefined,
      startDate: filters.dateRange?.[0] || undefined,
      endDate: filters.dateRange?.[1] || undefined,
    }
    const data = await adminApi.tradeRecords(params)
    records.value = data.records
    pager.total = data.total
  } finally {
    loading.value = false
  }
}

function search() {
  pager.page = 1
  loadRecords()
}

onMounted(loadRecords)
</script>

<template>
  <SectionPanel>
    <div class="section-heading">
      <div>
        <span class="eyebrow">Admin Ledger</span>
        <h2>全部成交记录</h2>
      </div>
    </div>

    <el-form :inline="true" :model="filters" class="filter-row">
      <el-form-item label="买家">
        <el-input v-model="filters.buyerKeyword" placeholder="买家用户名" clearable />
      </el-form-item>
      <el-form-item label="卖家">
        <el-input v-model="filters.sellerKeyword" placeholder="卖家用户名" clearable />
      </el-form-item>
      <el-form-item label="品牌">
        <el-input v-model="filters.brand" placeholder="车辆品牌" clearable />
      </el-form-item>
      <el-form-item label="成交日期">
        <el-date-picker
          v-model="filters.dateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="warning" @click="search">查询</el-button>
      </el-form-item>
    </el-form>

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
      <el-table-column label="交易状态" width="120">
        <template #default="{ row }">{{ statusLabel(row.tradeStatus) }}</template>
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
.filter-row {
  margin-bottom: 16px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}
</style>
