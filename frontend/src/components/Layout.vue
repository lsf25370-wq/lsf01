<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-icon"><el-icon :size="28"><Files /></el-icon></div>
        <div class="brand-text">
          <div class="brand-name">智能文档问答</div>
          <div class="brand-sub">Smart Doc QA</div>
        </div>
      </div>
      <nav class="nav">
        <router-link v-for="item in menuItems" :key="item.path" :to="item.path" class="nav-item" :class="{ active: currentPath === item.path }">
          <el-icon :size="20"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </router-link>
      </nav>
      <div class="sidebar-footer">
        <div class="user-card">
          <div class="avatar"><el-icon :size="20"><User /></el-icon></div>
          <div class="user-meta">
            <div class="user-name">{{ authStore.user?.username }}</div>
            <div class="user-role">{{ authStore.user?.role === 'ADMIN' ? '管理员' : '普通用户' }}</div>
          </div>
          <el-dropdown trigger="click">
            <el-icon :size="18" class="more-btn"><ArrowDown /></el-icon>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push('/profile')"><el-icon><Setting /></el-icon> 个人设置</el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout"><el-icon><SwitchButton /></el-icon> 退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </aside>
    <main class="main">
      <header class="header">
        <div class="header-left"><h2>{{ pageTitle }}</h2></div>
        <div class="header-right">
          <el-badge :value="3" :max="99" class="badge">
            <el-icon :size="22"><Bell /></el-icon>
          </el-badge>
        </div>
      </header>
      <div class="content"><slot /></div>
    </main>
  </div>
</template>

<script setup>
import { computed, markRaw } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { Files, House, FolderOpened, ChatSquare, User, ArrowDown, Setting, SwitchButton, Bell } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const currentPath = computed(() => route.path)

const menuItems = [
  { path: '/', label: '首页', icon: markRaw(House) },
  { path: '/documents', label: '文档管理', icon: markRaw(FolderOpened) },
  { path: '/qa', label: '智能问答', icon: markRaw(ChatSquare) }
]

const pageTitle = computed(() => {
  const map = { '/': '工作台', '/documents': '文档管理', '/qa': '智能问答', '/profile': '个人设置' }
  return map[currentPath.value] || '智能文档问答系统'
})

function handleLogout() {
  authStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.layout { display: flex; height: 100vh; overflow: hidden; }
.sidebar { width: 260px; background: linear-gradient(180deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%); color: #e0e6ed; display: flex; flex-direction: column; flex-shrink: 0; }
.brand { padding: 24px 20px; display: flex; align-items: center; gap: 14px; border-bottom: 1px solid rgba(255,255,255,.08); }
.brand-icon { width: 44px; height: 44px; background: linear-gradient(135deg, #667eea, #764ba2); border-radius: 12px; display: flex; align-items: center; justify-content: center; color: #fff; }
.brand-name { font-size: 17px; font-weight: 700; color: #fff; }
.brand-sub { font-size: 11px; color: #8899aa; margin-top: 2px; }
.nav { flex: 1; padding: 16px 12px; display: flex; flex-direction: column; gap: 4px; }
.nav-item { display: flex; align-items: center; gap: 12px; padding: 12px 16px; border-radius: 10px; color: #8899aa; font-size: 15px; font-weight: 500; transition: all .2s; }
.nav-item:hover { background: rgba(255,255,255,.06); color: #e0e6ed; }
.nav-item.active { background: linear-gradient(135deg, #667eea, #764ba2); color: #fff; box-shadow: 0 4px 15px rgba(102,126,234,.4); }
.sidebar-footer { padding: 16px; border-top: 1px solid rgba(255,255,255,.08); }
.user-card { display: flex; align-items: center; gap: 12px; padding: 10px 12px; border-radius: 10px; background: rgba(255,255,255,.04); }
.avatar { width: 38px; height: 38px; border-radius: 10px; background: linear-gradient(135deg, #667eea, #764ba2); display: flex; align-items: center; justify-content: center; color: #fff; flex-shrink: 0; }
.user-meta { flex: 1; min-width: 0; }
.user-name { font-size: 14px; font-weight: 600; color: #fff; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.user-role { font-size: 11px; color: #667eea; margin-top: 2px; }
.more-btn { color: #8899aa; cursor: pointer; transition: .2s; }
.more-btn:hover { color: #fff; }
.main { flex: 1; display: flex; flex-direction: column; overflow: hidden; }
.header { display: flex; align-items: center; justify-content: space-between; padding: 0 28px; height: 64px; background: #fff; border-bottom: 1px solid #e8ecf1; }
.header-left h2 { font-size: 20px; font-weight: 600; color: #1a1a2e; }
.badge { cursor: pointer; }
.content { flex: 1; overflow-y: auto; padding: 24px; }
</style>
