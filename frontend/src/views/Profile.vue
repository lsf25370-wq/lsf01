<template>
  <Layout>
    <div class="profile">
      <div class="profile-card">
        <div class="card-cover"></div>
        <div class="card-body">
          <div class="avatar-lg">
            <el-icon :size="36"><User /></el-icon>
          </div>
          <h2>{{ form.username }}</h2>
          <p class="role-tag">{{ form.role === 'ADMIN' ? '管理员' : '普通用户' }}</p>

          <el-divider />

          <el-form :model="form" label-width="90px" size="large">
            <el-form-item label="用户名">
              <el-input v-model="form.username" disabled />
            </el-form-item>
            <el-form-item label="邮箱">
              <el-input v-model="form.email" placeholder="请输入邮箱" />
            </el-form-item>
            <el-form-item label="新密码">
              <el-input v-model="form.newPassword" type="password" placeholder="留空则不修改" show-password />
            </el-form-item>
            <el-form-item label="确认密码">
              <el-input v-model="form.confirmPassword" type="password" placeholder="留空则不修改" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="save" round>保存修改</el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>
    </div>
  </Layout>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { authApi } from '@/api'
import { ElMessage } from 'element-plus'
import { User } from '@element-plus/icons-vue'
import Layout from '@/components/Layout.vue'
import request from '@/utils/request'

const authStore = useAuthStore()
const saving = ref(false)
const form = reactive({ username: '', email: '', role: '', newPassword: '', confirmPassword: '' })

onMounted(async () => {
  try { const r = await authApi.getCurrentUser(); const u = r.data; form.username = u.username; form.email = u.email || ''; form.role = u.role || 'USER' } catch {}
})

async function save() {
  if (form.newPassword && form.newPassword !== form.confirmPassword) { ElMessage.error('两次密码不一致'); return }
  saving.value = true
  try {
    const body = { username: form.username, email: form.email }
    if (form.newPassword) body.password = form.newPassword
    await request({ url: `/api/users/${authStore.user.id}`, method: 'put', data: body })
    authStore.user.email = form.email
    localStorage.setItem('user', JSON.stringify(authStore.user))
    ElMessage.success('保存成功')
    form.newPassword = ''; form.confirmPassword = ''
  } catch { ElMessage.error('保存失败') } finally { saving.value = false }
}
</script>

<style scoped>
.profile { max-width: 600px; margin: 0 auto; }
.profile-card { background: #fff; border-radius: 20px; overflow: hidden; box-shadow: 0 4px 20px rgba(0,0,0,.06); }
.card-cover { height: 100px; background: linear-gradient(135deg, #667eea, #764ba2, #f093fb); }
.card-body { padding: 0 32px 32px; text-align: center; margin-top: -40px; }
.avatar-lg { width: 80px; height: 80px; border-radius: 20px; background: linear-gradient(135deg, #667eea, #764ba2); display: inline-flex; align-items: center; justify-content: center; color: #fff; border: 4px solid #fff; box-shadow: 0 4px 15px rgba(102,126,234,.3); }
.card-body h2 { font-size: 22px; font-weight: 700; color: #1a1a2e; margin: 12px 0 4px; }
.role-tag { display: inline-block; padding: 2px 12px; border-radius: 20px; background: #eef2ff; color: #667eea; font-size: 12px; font-weight: 600; margin: 0; }
.el-divider { margin: 24px 0; }
.el-form { text-align: left; }
</style>
