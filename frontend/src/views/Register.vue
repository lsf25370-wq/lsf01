<template>
  <div class="reg-wrap">
    <div class="reg-card">
      <div class="card-header">
        <div class="logo-circle"><el-icon :size="32"><Files /></el-icon></div>
        <h1>创建账号</h1>
        <p>加入智能文档问答平台</p>
      </div>
      <el-form :model="form" :rules="rules" ref="formRef" class="reg-form">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" size="large" :prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="email">
          <el-input v-model="form.email" placeholder="邮箱（选填）" size="large" :prefix-icon="Message" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码（至少6位）" size="large" show-password :prefix-icon="Lock" />
        </el-form-item>
        <el-form-item prop="confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" placeholder="确认密码" size="large" show-password :prefix-icon="Lock" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="large" class="submit-btn" :loading="loading" @click="onRegister" round>注 册</el-button>
        </el-form-item>
      </el-form>
      <div class="card-footer">
        <span>已有账号？</span>
        <router-link to="/login">立即登录</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ElMessage } from 'element-plus'
import { Files, User, Message, Lock } from '@element-plus/icons-vue'

const router = useRouter()
const authStore = useAuthStore()
const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: '', email: '', password: '', confirmPassword: '' })

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '用户名长度为 3-50 个字符', trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: (_, v, cb) => v !== form.password ? cb(new Error('两次密码不一致')) : cb(), trigger: 'blur' }
  ]
}

async function onRegister() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await authStore.register({ username: form.username, email: form.email || undefined, password: form.password })
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch (e) {
    ElMessage.error('注册失败，用户名可能已存在')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.reg-wrap { width: 100%; max-width: 440px; z-index: 1; }
.reg-card { background: rgba(255,255,255,.95); backdrop-filter: blur(20px); border-radius: 24px; padding: 48px 40px; box-shadow: 0 24px 80px rgba(0,0,0,.2); }
.card-header { text-align: center; margin-bottom: 32px; }
.logo-circle { width: 64px; height: 64px; border-radius: 18px; background: linear-gradient(135deg, #667eea, #764ba2); display: inline-flex; align-items: center; justify-content: center; color: #fff; margin-bottom: 20px; }
.card-header h1 { font-size: 24px; font-weight: 700; color: #1a1a2e; margin: 0 0 6px; }
.card-header p { color: #8899aa; font-size: 14px; margin: 0; }
.reg-form { margin-bottom: 20px; }
.submit-btn { width: 100%; height: 48px; font-size: 16px; letter-spacing: 4px; background: linear-gradient(135deg, #667eea, #764ba2); border: none; }
.card-footer { text-align: center; font-size: 14px; color: #8899aa; }
.card-footer a { color: #667eea; font-weight: 600; margin-left: 6px; }
.card-footer a:hover { color: #764ba2; }
</style>
