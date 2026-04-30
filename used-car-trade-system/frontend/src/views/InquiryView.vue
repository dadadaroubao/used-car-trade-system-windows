<script setup>
import { onMounted, ref } from 'vue'
import SectionPanel from '@/components/SectionPanel.vue'
import { orderApi } from '@/api'
import { formatPrice, statusLabel, resolveAssetUrl } from '@/utils/format'

const orders = ref({ asBuyer: [], asSeller: [] })

onMounted(async () => {
  orders.value = await orderApi.mine()
})
</script>

<template>
  <div class="inquiry-page">
    <SectionPanel>
      <div class="section-heading">
        <div>
          <span class="eyebrow">As Buyer</span>
          <h2>我发起的咨询</h2>
        </div>
      </div>
      <div v-if="orders.asBuyer.length" class="order-list">
        <article v-for="item in orders.asBuyer" :key="item.id" class="order-card">
          <img :src="resolveAssetUrl(item.car.coverImage)" :alt="item.car.title" />
          <div>
            <strong>{{ item.car.title }}</strong>
            <p class="muted">{{ item.message }}</p>
            <p>{{ formatPrice(item.car.price) }} · {{ statusLabel(item.status) }}</p>
            <p class="muted">卖家：{{ item.seller.nickname }} / {{ item.seller.phone }}</p>
          </div>
        </article>
      </div>
      <div v-else class="empty-box">暂时没有买家侧咨询记录。</div>
    </SectionPanel>

    <SectionPanel>
      <div class="section-heading">
        <div>
          <span class="eyebrow">As Seller</span>
          <h2>收到的咨询</h2>
        </div>
      </div>
      <div v-if="orders.asSeller.length" class="order-list">
        <article v-for="item in orders.asSeller" :key="item.id" class="order-card">
          <img :src="resolveAssetUrl(item.car.coverImage)" :alt="item.car.title" />
          <div>
            <strong>{{ item.car.title }}</strong>
            <p class="muted">{{ item.message }}</p>
            <p>{{ formatPrice(item.car.price) }} · {{ statusLabel(item.status) }}</p>
            <p class="muted">买家：{{ item.buyer.nickname }} / {{ item.buyer.phone }}</p>
          </div>
        </article>
      </div>
      <div v-else class="empty-box">暂时没有卖家侧咨询记录。</div>
    </SectionPanel>
  </div>
</template>

<style scoped>
.inquiry-page {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.order-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.order-card {
  display: grid;
  grid-template-columns: 140px 1fr;
  gap: 18px;
  padding: 16px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.04);
}

.order-card img {
  width: 100%;
  height: 100px;
  object-fit: cover;
  border-radius: 14px;
}
</style>
