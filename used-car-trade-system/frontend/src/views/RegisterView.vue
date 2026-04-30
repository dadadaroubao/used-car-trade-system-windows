<script setup>
import { reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()
const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  phone: '',
  email: '',
})

async function submitRegister() {
  try {
    const payload = await authApi.register(form)
    authStore.setSession(payload)
    ElMessage.success('注册成功')
    router.push('/')
  } catch (error) {
    ElMessage.error(error.message)
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-copy fade-in">
      <span class="eyebrow">Create Account</span>
      <h1>注册后可作为买家和卖家参与完整交易流程。</h1>
      <p>注册成功后默认角色为普通用户，之后即可发布、编辑和购买车辆。</p>
      <el-button text type="warning" @click="$router.push('/login')">已有账号？去登录</el-button>
    </div>

    <div class="auth-card section-panel fade-in">
      <div class="card-inner">
        <h2>注册账号</h2>
        <el-form label-position="top" :model="form">
          <el-form-item label="用户名">
            <el-input v-model="form.username" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="form.email" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="form.password" type="password" show-password />
          </el-form-item>
          <el-form-item label="确认密码">
            <el-input v-model="form.confirmPassword" type="password" show-password />
          </el-form-item>
          <el-button type="warning" size="large" class="full-btn" @click="submitRegister">注册并登录</el-button>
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
