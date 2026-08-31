<template>
  <Layout>
    <div class="qa">
      <div class="qa-layout">
        <div class="qa-sidebar">
          <h3>筛选文档</h3>
          <el-checkbox-group v-model="selectedDocs" class="doc-list">
            <el-checkbox v-for="doc in docList" :key="doc.id" :label="doc.id" :value="doc.id" class="doc-item">
              {{ doc.originalFilename }}
            </el-checkbox>
          </el-checkbox-group>
          <div v-if="docList.length === 0" class="empty-hint">暂无文档，请先上传</div>
        </div>

        <div class="qa-chat">
          <div class="chat-messages" ref="chatRef">
            <div v-for="(msg, i) in messages" :key="i" class="msg-row" :class="msg.role">
              <div class="msg-avatar">
                <el-icon :size="20"><User v-if="msg.role==='user'" /><Cpu v-else /></el-icon>
              </div>
              <div class="msg-body">
                <div class="msg-text">{{ msg.content }}</div>
                <div v-if="msg.sources?.length" class="msg-sources">
                  <div class="src-title">引用来源：</div>
                  <div v-for="(s, si) in msg.sources" :key="si" class="src-item">
                    <span class="src-score">相似度 {{ (s.score * 100).toFixed(1) }}%</span>
                    <div class="src-text">{{ s.content }}</div>
                  </div>
                </div>
                <div class="msg-meta" v-if="msg.time">
                  {{ msg.time }}ms
                  <span v-if="msg.cached" class="cache-badge">缓存命中</span>
                </div>
              </div>
            </div>
            <div v-if="loading" class="msg-row assistant">
              <div class="msg-avatar"><el-icon :size="20"><Cpu /></el-icon></div>
              <div class="msg-body"><div class="think-dots"><span></span><span></span><span></span></div></div>
            </div>
          </div>
          <div class="chat-input-bar">
            <el-input v-model="question" placeholder="输入您的问题，按 Enter 发送..." size="large" @keyup.enter="send" clearable />
            <el-button type="primary" size="large" :loading="loading" @click="send" round>
              <el-icon><Promotion /></el-icon> 发送
            </el-button>
          </div>
        </div>
      </div>
    </div>
  </Layout>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { documentApi, qaApi } from '@/api'
import { User, Cpu, Promotion } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import Layout from '@/components/Layout.vue'

const docList = ref([])
const selectedDocs = ref([])
const messages = ref([{ role: 'assistant', content: '你好！我是智能文档问答助手。请上传文档后向我提问，我会基于文档内容为你提供精准答案。' }])
const question = ref('')
const loading = ref(false)
const chatRef = ref(null)

onMounted(() => { documentApi.list().then(r => docList.value = r.data).catch(() => {}) })

async function send() {
  const q = question.value.trim()
  if (!q || loading.value) return
  messages.value.push({ role: 'user', content: q })
  question.value = ''
  loading.value = true
  await nextTick(); scrollBottom()
  try {
    // 构造对话历史（排除首条欢迎语，最多保留最近 12 条）
    const history = messages.value
      .filter(m => m.content && m.role !== 'system')
      .slice(-12)
      .map(m => ({ role: m.role, content: m.content }))
    const res = await qaApi.ask({ question: q, documentIds: selectedDocs.value.length ? selectedDocs.value : undefined, history, useCache: true })
    messages.value.push({ role: 'assistant', content: res.data.answer, sources: res.data.sources, time: res.data.responseTime, cached: res.data.isCached })
  } catch {
    messages.value.push({ role: 'assistant', content: '抱歉，暂时无法回答。请确保 AI 服务已启动。' })
  } finally {
    loading.value = false
    await nextTick(); scrollBottom()
  }
}

function scrollBottom() {
  const el = chatRef.value
  if (el) el.scrollTop = el.scrollHeight
}
</script>

<style scoped>
.qa { max-width: 1400px; margin: 0 auto; height: calc(100vh - 112px); }
.qa-layout { display: flex; gap: 20px; height: 100%; }
.qa-sidebar { width: 280px; background: #fff; border-radius: 16px; padding: 20px; box-shadow: 0 2px 12px rgba(0,0,0,.04); overflow-y: auto; flex-shrink: 0; }
.qa-sidebar h3 { font-size: 16px; font-weight: 600; color: #1a1a2e; margin: 0 0 16px; }
.doc-list { display: flex; flex-direction: column; gap: 6px; }
.doc-item { margin-right: 0 !important; }
.empty-hint { text-align: center; color: #bbb; font-size: 13px; padding: 20px 0; }
.qa-chat { flex: 1; display: flex; flex-direction: column; background: #fff; border-radius: 16px; box-shadow: 0 2px 12px rgba(0,0,0,.04); overflow: hidden; }
.chat-messages { flex: 1; overflow-y: auto; padding: 20px 24px; display: flex; flex-direction: column; gap: 20px; }
.msg-row { display: flex; gap: 12px; }
.msg-row.user { flex-direction: row-reverse; }
.msg-avatar { width: 38px; height: 38px; border-radius: 12px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.msg-row.user .msg-avatar { background: #667eea; color: #fff; }
.msg-row.assistant .msg-avatar { background: #f0f0ff; color: #667eea; }
.msg-body { max-width: 75%; }
.msg-text { padding: 12px 16px; border-radius: 14px; font-size: 15px; line-height: 1.65; }
.msg-row.user .msg-text { background: linear-gradient(135deg, #667eea, #764ba2); color: #fff; border-bottom-right-radius: 4px; }
.msg-row.assistant .msg-text { background: #f4f5f9; color: #2d3748; border-bottom-left-radius: 4px; }
.msg-sources { margin-top: 10px; padding: 12px; background: #fffbeb; border-radius: 10px; font-size: 13px; }
.src-title { font-weight: 600; color: #b45309; margin-bottom: 6px; }
.src-item { margin-bottom: 6px; padding: 8px; background: #fff; border-radius: 6px; }
.src-score { font-size: 11px; color: #92400e; }
.src-text { color: #555; margin-top: 2px; line-height: 1.5; }
.msg-meta { font-size: 11px; color: #aaa; margin-top: 6px; text-align: right; }
.cache-badge { display: inline-block; margin-left: 6px; padding: 2px 8px; background: #d1fae5; color: #065f46; border-radius: 10px; font-size: 10px; }
.think-dots { display: flex; gap: 6px; padding: 14px 16px; }
.think-dots span { width: 8px; height: 8px; border-radius: 50%; background: #667eea; animation: bounce 1.4s infinite ease-in-out both; }
.think-dots span:nth-child(1) { animation-delay: -.32s; }
.think-dots span:nth-child(2) { animation-delay: -.16s; }
@keyframes bounce { 0%,80%,100% { transform: scale(0); } 40% { transform: scale(1); } }
.chat-input-bar { display: flex; gap: 12px; padding: 16px 20px; border-top: 1px solid #eef0f5; background: #fafbfc; }
.chat-input-bar .el-input { flex: 1; }
</style>
