<template>
  <Layout>
    <div class="home">
      <div class="hero">
        <div class="hero-text">
          <h1>欢迎回来，{{ authStore.user?.username }}</h1>
          <p>智能文档问答系统 — 基于大语言模型 + 向量数据库构建的企业级知识管理平台</p>
        </div>
        <div class="hero-actions">
          <el-button type="primary" size="large" round @click="router.push('/qa')">
            <el-icon><ChatSquare /></el-icon> 开始提问
          </el-button>
          <el-button size="large" round @click="router.push('/documents')">
            <el-icon><FolderOpened /></el-icon> 管理文档
          </el-button>
        </div>
      </div>

      <div class="stats-row">
        <div class="stat-card">
          <div class="stat-icon s-blue"><el-icon :size="24"><Document /></el-icon></div>
          <div class="stat-body">
            <div class="stat-val">{{ stats.documents }}</div>
            <div class="stat-lbl">文档总数</div>
          </div>
        </div>
        <div class="stat-card">
          <div class="stat-icon s-green"><el-icon :size="24"><ChatSquare /></el-icon></div>
          <div class="stat-body">
            <div class="stat-val">{{ stats.qaCount }}</div>
            <div class="stat-lbl">问答次数</div>
          </div>
        </div>
        <div class="stat-card">
          <div class="stat-icon s-purple"><el-icon :size="24"><User /></el-icon></div>
          <div class="stat-body">
            <div class="stat-val">{{ stats.users }}</div>
            <div class="stat-lbl">系统用户</div>
          </div>
        </div>
        <div class="stat-card">
          <div class="stat-icon s-orange"><el-icon :size="24"><Timer /></el-icon></div>
          <div class="stat-body">
            <div class="stat-val">{{ stats.cacheRate }}%</div>
            <div class="stat-lbl">缓存命中率</div>
          </div>
        </div>
      </div>

      <div class="section">
        <h2 class="section-title">核心功能</h2>
        <div class="features">
          <div class="feature" v-for="f in features" :key="f.title">
            <div class="feat-icon"><el-icon :size="26"><component :is="f.icon" /></el-icon></div>
            <h3>{{ f.title }}</h3>
            <p>{{ f.desc }}</p>
          </div>
        </div>
      </div>
    </div>
  </Layout>
</template>

<script setup>
import { ref, markRaw } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import Layout from '@/components/Layout.vue'
import { ChatSquare, FolderOpened, Document, User, Timer, Upload, Cpu, Search, Lock } from '@element-plus/icons-vue'

const router = useRouter()
const authStore = useAuthStore()
const stats = ref({ documents: 0, qaCount: 0, users: 1, cacheRate: 0 })

const features = [
  { icon: markRaw(Upload), title: '文档上传解析', desc: '支持 PDF、Word、TXT 等多种格式，自动解析与智能分段' },
  { icon: markRaw(Cpu), title: 'AI 智能问答', desc: '基于大语言模型，对文档内容精准问答并标注引用来源' },
  { icon: markRaw(Search), title: '向量语义检索', desc: '集成 Milvus 向量数据库，实现高效的语义相似度检索' },
  { icon: markRaw(Lock), title: '权限与安全', desc: '完善的用户权限管理、JWT 认证，保障数据安全合规' }
]
</script>

<style scoped>
.home { max-width: 1200px; margin: 0 auto; }
.hero { background: linear-gradient(135deg, #667eea 0%, #764ba2 50%, #f093fb 100%); border-radius: 20px; padding: 48px; color: #fff; display: flex; justify-content: space-between; align-items: center; margin-bottom: 28px; }
.hero-text h1 { font-size: 28px; font-weight: 700; margin: 0 0 10px; }
.hero-text p { opacity: .85; font-size: 15px; margin: 0; max-width: 480px; line-height: 1.7; }
.hero-actions { display: flex; gap: 12px; flex-shrink: 0; }
.hero-actions .el-button--primary { background: #fff; color: #667eea; border: none; }
.hero-actions .el-button--default { background: rgba(255,255,255,.15); color: #fff; border: 1px solid rgba(255,255,255,.25); }
.hero-actions .el-button--default:hover { background: rgba(255,255,255,.25); }
.stats-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 20px; margin-bottom: 32px; }
.stat-card { background: #fff; border-radius: 16px; padding: 24px; display: flex; align-items: center; gap: 18px; box-shadow: 0 2px 12px rgba(0,0,0,.04); }
.stat-icon { width: 52px; height: 52px; border-radius: 14px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.s-blue { background: #eef2ff; color: #667eea; }
.s-green { background: #ecfdf5; color: #10b981; }
.s-purple { background: #f5f3ff; color: #8b5cf6; }
.s-orange { background: #fff7ed; color: #f97316; }
.stat-val { font-size: 28px; font-weight: 700; color: #1a1a2e; }
.stat-lbl { font-size: 13px; color: #8899aa; margin-top: 2px; }
.section { margin-bottom: 32px; }
.section-title { font-size: 20px; font-weight: 700; color: #1a1a2e; margin: 0 0 20px; }
.features { display: grid; grid-template-columns: repeat(4, 1fr); gap: 20px; }
.feature { background: #fff; border-radius: 16px; padding: 28px 24px; box-shadow: 0 2px 12px rgba(0,0,0,.04); text-align: center; transition: transform .2s, box-shadow .2s; }
.feature:hover { transform: translateY(-4px); box-shadow: 0 8px 30px rgba(0,0,0,.08); }
.feat-icon { width: 56px; height: 56px; border-radius: 14px; background: linear-gradient(135deg, #eef2ff, #f5f3ff); display: inline-flex; align-items: center; justify-content: center; color: #667eea; margin-bottom: 16px; }
.feature h3 { font-size: 16px; font-weight: 600; color: #1a1a2e; margin: 0 0 8px; }
.feature p { font-size: 14px; color: #8899aa; line-height: 1.6; margin: 0; }
</style>
