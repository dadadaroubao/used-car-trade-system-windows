<script setup>
import { computed } from 'vue'
import { formatMileage, formatPrice, resolveAssetUrl, statusLabel } from '@/utils/format'

const props = defineProps({
  car: {
    type: Object,
    required: true,
  },
  showStatus: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['view', 'favorite'])

const imageUrl = computed(() => resolveAssetUrl(props.car.coverImage || props.car.images?.[0]))
const sellerLabel = computed(() => props.car.seller?.nickname || '平台车源')
const isDemoArtwork = computed(() => /\/demo-[^/]+\.svg$/i.test(props.car.coverImage || props.car.images?.[0] || ''))
</script>

<template>
  <article class="car-card fade-in">
    <div class="car-media" :class="{ 'demo-artwork': isDemoArtwork }">
      <img :src="imageUrl" :alt="car.title" />
      <span v-if="showStatus" class="info-badge media-status">{{ statusLabel(car.status) }}</span>
    </div>
    <div class="car-body">
      <div class="car-copy">
        <h3>{{ car.title }}</h3>
        <div class="car-meta">
          <span>{{ car.regYear }} 年</span>
          <span>{{ formatMileage(car.mileage) }}</span>
          <span>{{ car.gearbox }}</span>
          <span>{{ car.fuelType }}</span>
        </div>
      </div>
      <div class="car-footer">
        <div class="price-block">
          <span class="price-label">挂牌价</span>
          <strong>{{ formatPrice(car.price) }}</strong>
        </div>
        <div class="footer-bottom">
          <p>{{ car.city }} · {{ sellerLabel }}</p>
          <div class="actions">
            <el-button class="favorite-btn" circle plain @click="$emit('favorite', car)">♥</el-button>
            <el-button class="view-btn" type="warning" @click="$emit('view', car)">查看详情</el-button>
          </div>
        </div>
      </div>
    </div>
  </article>
</template>

<style scoped>
.car-card {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
  border-radius: 28px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.045), rgba(255, 255, 255, 0.02));
  box-shadow: 0 18px 50px rgba(0, 0, 0, 0.26);
  transition: transform 0.28s ease, border-color 0.28s ease;
}

.car-card:hover {
  transform: translateY(-6px);
  border-color: rgba(240, 180, 95, 0.4);
}

.car-media {
  position: relative;
  min-height: 220px;
  aspect-ratio: 16 / 10;
  overflow: hidden;
  background:
    radial-gradient(circle at 16% 18%, rgba(240, 180, 95, 0.18), transparent 32%),
    linear-gradient(180deg, rgba(255, 255, 255, 0.02), rgba(9, 13, 18, 0.2));
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.car-media::after {
  content: '';
  position: absolute;
  inset: auto 0 0;
  height: 36%;
  background: linear-gradient(180deg, transparent, rgba(12, 16, 21, 0.58));
  pointer-events: none;
}

.car-media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 56%;
  display: block;
  transform: scale(1.02);
  transition: transform 0.36s ease;
}

.car-card:hover .car-media img {
  transform: scale(1.06);
}

.demo-artwork img {
  object-position: center 62%;
  transform: scale(1.1);
}

.media-status {
  position: absolute;
  top: 16px;
  right: 16px;
  z-index: 1;
}

.car-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding: 22px;
}

.car-copy {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.car-body h3 {
  margin: 0;
  font-family: 'Noto Serif SC', serif;
  font-size: clamp(20px, 2vw, 22px);
  line-height: 1.32;
  display: -webkit-box;
  min-height: calc(1.32em * 2);
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.car-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.car-meta span {
  display: inline-flex;
  align-items: center;
  min-height: 34px;
  padding: 8px 12px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.06);
  background: rgba(255, 255, 255, 0.035);
  color: var(--muted);
  font-size: 13px;
  line-height: 1;
}

.car-footer {
  margin-top: auto;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-top: 18px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.price-block {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.price-label {
  color: rgba(240, 180, 95, 0.82);
  font-size: 12px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
}

.car-footer strong {
  display: block;
  font-family: 'Bebas Neue', sans-serif;
  font-size: clamp(40px, 4vw, 46px);
  line-height: 0.96;
  letter-spacing: 0.03em;
  white-space: nowrap;
}

.footer-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.car-footer p {
  margin: 0;
  color: var(--muted);
  line-height: 1.5;
}

.actions {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.favorite-btn {
  flex: 0 0 auto;
}

.view-btn {
  min-width: 128px;
}

@media (max-width: 760px) {
  .car-body {
    padding: 18px;
  }

  .car-media {
    min-height: 200px;
  }

  .footer-bottom {
    flex-direction: column;
    align-items: stretch;
  }

  .actions {
    width: 100%;
  }

  .view-btn {
    flex: 1;
  }
}
</style>
