<template>
  <div class="login-wrap">
    <div class="login-card">
      <div class="card-header">
        <div class="logo-circle">
          <el-icon :size="32"><Files /></el-icon>
        </div>
        <h1>智能文档问答系统</h1>
        <p>基于大语言模型的智能文档问答平台</p>
      </div>
      <el-form :model="form" :rules="rules" ref="formRef" class="login-form">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" size="large" :prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" size="large" show-password :prefix-icon="Lock" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="large" class="submit-btn" :loading="loading" @click="onLogin" round>登 录</el-button>
        </el-form-item>
      </el-form>
      <div class="card-footer">
        <span>还没有账号？</span>
        <router-link to="/register">立即注册</router-link>
      </div>
    </div>
    <div class="login-bg-text">Smart Document Q&A</div>
  </div>
</template>

<script setup>
import { ref, reactive, shallowRef } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ElMessage } from 'element-plus'
import { Files, User, Lock } from '@element-plus/icons-vue'

const router = useRouter()
const authStore = useAuthStore()
const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function onLogin() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await authStore.login(form)
    ElMessage.success('登录成功，欢迎回来！')
    router.push('/')
  } catch (e) {
    ElMessage.error('用户名或密码错误')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrap { position: relative; width: 100%; max-width: 440px; z-index: 1; }
.login-card { background: rgba(255,255,255,.95); backdrop-filter: blur(20px); border-radius: 24px; padding: 48px 40px; box-shadow: 0 24px 80px rgba(0,0,0,.2); }
.card-header { text-align: center; margin-bottom: 36px; }
.logo-circle { width: 64px; height: 64px; border-radius: 18px; background: linear-gradient(135deg, #667eea, #764ba2); display: inline-flex; align-items: center; justify-content: center; color: #fff; margin-bottom: 20px; }
.card-header h1 { font-size: 24px; font-weight: 700; color: #1a1a2e; margin: 0 0 8px; }
.card-header p { color: #8899aa; font-size: 14px; margin: 0; }
.login-form { margin-bottom: 24px; }
.submit-btn { width: 100%; height: 48px; font-size: 16px; letter-spacing: 4px; background: linear-gradient(135deg, #667eea, #764ba2); border: none; }
.card-footer { text-align: center; font-size: 14px; color: #8899aa; }
.card-footer a { color: #667eea; font-weight: 600; margin-left: 6px; }
.card-footer a:hover { color: #764ba2; }
.login-bg-text { position: fixed; bottom: 40px; right: 60px; font-size: 120px; font-weight: 900; color: rgba(255,255,255,.04); pointer-events: none; white-space: nowrap; }
</style>
