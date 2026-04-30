import { createRouter, createWebHistory } from 'vue-router'
import MainLayout from '@/layouts/MainLayout.vue'
import HomeView from '@/views/HomeView.vue'
import LoginView from '@/views/LoginView.vue'
import RegisterView from '@/views/RegisterView.vue'
import CarDetailView from '@/views/CarDetailView.vue'
import PublishView from '@/views/PublishView.vue'
import CarEditView from '@/views/CarEditView.vue'
import MyCarsView from '@/views/MyCarsView.vue'
import FavoritesView from '@/views/FavoritesView.vue'
import InquiryView from '@/views/InquiryView.vue'
import TradeRecordsView from '@/views/TradeRecordsView.vue'
import AdminReviewView from '@/views/AdminReviewView.vue'
import AdminTradeRecordsView from '@/views/AdminTradeRecordsView.vue'
import AnalyticsView from '@/views/AnalyticsView.vue'

const routes = [
  {
    path: '/',
    component: MainLayout,
    children: [
      { path: '', name: 'home', component: HomeView },
      { path: 'cars/:id', name: 'car-detail', component: CarDetailView },
      { path: 'publish', name: 'publish', component: PublishView, meta: { requiresAuth: true } },
      { path: 'cars/:id/edit', name: 'car-edit', component: CarEditView, meta: { requiresAuth: true } },
      { path: 'mine/cars', name: 'mine-cars', component: MyCarsView, meta: { requiresAuth: true } },
      { path: 'mine/favorites', name: 'favorites', component: FavoritesView, meta: { requiresAuth: true } },
      { path: 'mine/inquiries', name: 'inquiries', component: InquiryView, meta: { requiresAuth: true } },
      { path: 'mine/trade-records', name: 'trade-records', component: TradeRecordsView, meta: { requiresAuth: true } },
      { path: 'admin/review', name: 'admin-review', component: AdminReviewView, meta: { requiresAuth: true, adminOnly: true } },
      { path: 'admin/trade-records', name: 'admin-trade-records', component: AdminTradeRecordsView, meta: { requiresAuth: true, adminOnly: true } },
      { path: 'analytics', name: 'analytics', component: AnalyticsView },
    ],
  },
  { path: '/login', name: 'login', component: LoginView },
  { path: '/register', name: 'register', component: RegisterView },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  },
})

router.beforeEach((to) => {
  const token = localStorage.getItem('used-car-token')
  const user = JSON.parse(localStorage.getItem('used-car-user') || 'null')
  if (to.meta.requiresAuth && !token) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.adminOnly && user?.role !== 'ADMIN') {
    return { name: 'home' }
  }
  if ((to.name === 'login' || to.name === 'register') && token) {
    return { name: 'home' }
  }
  return true
})

export default router
