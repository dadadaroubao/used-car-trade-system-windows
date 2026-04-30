<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const menu = computed(() => [
  { label: '车源大厅', path: '/' },
  { label: '智能分析', path: '/analytics' },
  ...(authStore.isLoggedIn ? [
    { label: '发布车辆', path: '/publish' },
    { label: '我的车源', path: '/mine/cars' },
    { label: '我的收藏', path: '/mine/favorites' },
    { label: '我的咨询', path: '/mine/inquiries' },
    { label: '成交记录', path: '/mine/trade-records' },
  ] : []),
  ...(authStore.isAdmin ? [
    { label: '审核中心', path: '/admin/review' },
    { label: '全部成交', path: '/admin/trade-records' },
  ] : []),
])

function goLogin() {
  router.push('/login')
}

function logout() {
  authStore.logout()
  router.push('/')
}
</script>

<template>
  <div class="page-shell">
    <header class="topbar fade-in">
      <div class="brand" @click="$router.push('/')">
        <span class="brand-mark" aria-hidden="true">
          <span>车</span>
          <span>易</span>
        </span>
        <div class="brand-copy">
          <strong>Spark Used Car Exchange</strong>
          <small>二手车交易 · 智能分析 · 价格预测</small>
        </div>
      </div>

      <nav class="nav">
        <a
          v-for="item in menu"
          :key="item.path"
          :class="{ active: route.path === item.path }"
          @click.prevent="$router.push(item.path)"
        >
          {{ item.label }}
        </a>
      </nav>

      <div class="actions">
        <template v-if="authStore.isLoggedIn">
          <div class="user-tag">
            <span class="chip">{{ authStore.user?.role === 'ADMIN' ? '管理员' : '普通用户' }}</span>
            <strong>{{ authStore.user?.nickname }}</strong>
          </div>
          <el-button type="warning" plain @click="logout">退出</el-button>
        </template>
        <el-button v-else type="warning" @click="goLogin">登录 / 注册</el-button>
      </div>
    </header>

    <main class="page-content">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.topbar {
  position: sticky;
  top: 0;
  z-index: 40;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  max-width: 1260px;
  margin: 0 auto 28px;
  padding: 18px 24px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  backdrop-filter: blur(20px);
  background: rgba(11, 14, 18, 0.48);
}

.brand {
  display: flex;
  align-items: center;
  gap: 14px;
  cursor: pointer;
  min-width: 0;
}

.brand-mark {
  flex: 0 0 auto;
  display: grid;
  grid-template-rows: repeat(2, minmax(0, 1fr));
  place-items: center;
  width: 72px;
  height: 72px;
  padding: 8px 0;
  border-radius: 20px;
  background: linear-gradient(135deg, rgba(240, 180, 95, 0.9), rgba(255, 127, 69, 0.8));
  color: #1a130b;
  overflow: hidden;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.18);
}

.brand-mark span {
  display: block;
  font-family: 'Noto Serif SC', serif;
  font-size: 30px;
  font-weight: 700;
  line-height: 1;
}

.brand-copy {
  min-width: 0;
}

.brand strong {
  display: block;
  font-size: 16px;
  line-height: 1.1;
  white-space: nowrap;
}

.brand small {
  color: var(--muted);
  white-space: nowrap;
}

.nav {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: nowrap;
  min-width: 0;
}

.nav a {
  padding: 8px 10px;
  border-radius: 999px;
  color: var(--muted);
  font-size: 14px;
  white-space: nowrap;
  transition: 0.25s ease;
}

.nav a:hover,
.nav a.active {
  background: rgba(255, 255, 255, 0.08);
  color: var(--text);
}

.actions,
.user-tag {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-tag {
  min-width: 0;
}

.user-tag strong {
  white-space: nowrap;
  line-height: 1.1;
  font-size: 15px;
}

@media (max-width: 960px) {
  .topbar {
    position: static;
    flex-direction: column;
    align-items: flex-start;
    padding: 18px 0;
    background: transparent;
    backdrop-filter: none;
  }

  .nav {
    width: 100%;
    overflow-x: auto;
  }
}
</style>
