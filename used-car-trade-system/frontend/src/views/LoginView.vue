<script setup>
import { reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const loginForm = reactive({ username: '', password: '' })

async function submitLogin() {
  try {
    const payload = await authApi.login(loginForm)
    authStore.setSession(payload)
    ElMessage.success('登录成功')
    router.push(route.query.redirect || '/')
  } catch (error) {
    ElMessage.error(error.message)
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-copy fade-in">
      <span class="eyebrow">Access Control</span>
      <h1>登录后即可发布车辆、编辑车源、发起购买和查看成交记录。</h1>
      <p>演示账号默认密码为 <code>Admin@123</code>。管理员账号为 <code>admin</code>，普通账号可使用 <code>buyer01</code>、<code>seller01</code>。</p>
      <el-button text type="warning" @click="$router.push('/register')">没有账号？去注册</el-button>
    </div>

    <div class="auth-card section-panel fade-in">
      <div class="card-inner">
        <h2>账号登录</h2>
        <el-form label-position="top" :model="loginForm">
          <el-form-item label="用户名">
            <el-input v-model="loginForm.username" placeholder="admin / buyer01" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="loginForm.password" type="password" show-password placeholder="Admin@123" />
          </el-form-item>
          <el-button type="warning" size="large" class="full-btn" @click="submitLogin">立即登录</el-button>
        </el-form>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 24px;
  align-items: center;
  max-width: 1180px;
  margin: 0 auto;
  padding: 40px 24px;
}

.auth-copy h1 {
  margin: 18px 0;
  font-family: 'Noto Serif SC', serif;
  font-size: clamp(32px, 5vw, 58px);
  line-height: 1.18;
}

.auth-copy p {
  color: var(--muted);
  font-size: 16px;
  line-height: 1.9;
}

.card-inner {
  position: relative;
  z-index: 1;
  padding: 30px;
}

.full-btn {
  width: 100%;
  margin-top: 10px;
}

@media (max-width: 900px) {
  .auth-page {
    grid-template-columns: 1fr;
    padding: 18px;
  }
}
</style>
