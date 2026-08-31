<template>
  <Layout>
    <div class="qa">
      <div class="qa-layout">
        <div class="qa-sidebar">
          <el-button type="primary" size="large" class="new-chat-btn" @click="newConversation" round>
            <el-icon><Plus /></el-icon> 新对话
          </el-button>

          <div class="conv-list" v-if="conversations.length">
            <div
              v-for="c in conversations"
              :key="c.conversationId"
              class="conv-item"
              :class="{ active: c.conversationId === currentConvId }"
              @click="switchConversation(c.conversationId)"
            >
              <div class="conv-title">{{ c.title }}</div>
              <div class="conv-meta">{{ c.messageCount }} 条 · {{ formatTime(c.lastTime) }}</div>
              <el-icon class="conv-del" @click.stop="removeConversation(c.conversationId)"><Delete /></el-icon>
            </div>
          </div>
          <div v-else class="empty-hint">暂无历史会话</div>

          <el-divider />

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
                  <div v-for="(group, gi) in groupSources(msg.sources)" :key="gi" class="src-group">
                    <div class="src-group-name">{{ docName(group[0]) }}</div>
                    <div v-for="(s, si) in group[1]" :key="si" class="src-item">
                      <span class="src-score">相似度 {{ (s.score * 100).toFixed(1) }}%</span>
                      <div class="src-text" v-html="highlight(s.content, currentKeywords)"></div>
                    </div>
                  </div>
                </div>
                <div class="msg-meta" v-if="msg.time || msg.streaming">
                  <template v-if="msg.time">{{ msg.time }}ms</template>
                  <template v-else-if="msg.streaming"><span class="stream-badge">正在生成…</span></template>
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
            <el-input v-model="question" placeholder="输入您的问题，按 Enter 发送..." size="large" @keyup.enter="send" clearable :disabled="streaming" />
            <el-button type="primary" size="large" :loading="streaming" @click="send" round>
              <el-icon><Promotion /></el-icon> 发送
            </el-button>
          </div>
        </div>
      </div>
    </div>
  </Layout>
</template>

<script setup>
import { ref, onMounted, nextTick, computed } from 'vue'
import { documentApi, qaApi } from '@/api'
import { User, Cpu, Promotion, Plus, Delete } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import Layout from '@/components/Layout.vue'

const docList = ref([])
const selectedDocs = ref([])
const conversations = ref([])
const currentConvId = ref(crypto.randomUUID())
const currentKeywords = ref([])
const messages = ref([{ role: 'assistant', content: '你好！我是智能文档问答助手。请上传文档后向我提问，我会基于文档内容为你提供精准答案。' }])
const question = ref('')
const streaming = ref(false)
const loading = ref(false)
const chatRef = ref(null)

const STOP_WORDS = ['的', '了', '吗', '呢', '啊', '是', '什么', '怎么', '如何', '请问', '这个', '那个', '一下', '吧', 'and', 'the', 'is', 'are', 'a', 'an', 'to', 'of', 'in', 'on', 'for', 'with', '请', '帮我']

const docNameMap = computed(() => {
  const map = {}
  docList.value.forEach(d => { map[d.id] = d.originalFilename })
  return map
})

onMounted(() => {
  documentApi.list().then(r => docList.value = r.data).catch(() => {})
  loadConversations()
})

function docName(id) {
  return docNameMap.value[id] || `文档 #${id}`
}

function formatTime(t) {
  if (!t) return ''
  return new Date(t).toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}

async function loadConversations() {
  try {
    const res = await qaApi.conversations()
    conversations.value = res.data || []
  } catch { conversations.value = [] }
}

function newConversation() {
  if (streaming.value) return
  currentConvId.value = crypto.randomUUID()
  currentKeywords.value = []
  messages.value = [{ role: 'assistant', content: '你好！我是智能文档问答助手。请上传文档后向我提问，我会基于文档内容为你提供精准答案。' }]
  loadConversations()
}

async function switchConversation(id) {
  if (streaming.value || id === currentConvId.value) return
  currentConvId.value = id
  currentKeywords.value = []
  messages.value = [{ role: 'assistant', content: '你好！我是智能文档问答助手。' }]
  try {
    const res = await qaApi.history(id)
    ;(res.data || []).forEach(m => {
      messages.value.push({
        role: m.role,
        content: m.content || '',
        sources: m.sources || [],
        time: m.responseTime,
        cached: m.isCached
      })
    })
  } catch {}
  await nextTick(); scrollBottom()
}

async function removeConversation(id) {
  if (streaming.value) return
  try {
    await ElMessageBox.confirm('确定删除该会话吗？', '提示', { type: 'warning' })
  } catch { return }
  await qaApi.clear(id).catch(() => {})
  if (id === currentConvId.value) newConversation()
  loadConversations()
}

async function send() {
  const q = question.value.trim()
  if (!q || streaming.value) return
  messages.value.push({ role: 'user', content: q })
  const assistantMsg = { role: 'assistant', content: '', sources: [], time: null, cached: false, streaming: true }
  messages.value.push(assistantMsg)
  question.value = ''
  streaming.value = true
  currentKeywords.value = extractKeywords(q)
  await nextTick(); scrollBottom()

  const startTime = Date.now()
  const history = messages.value
    .filter(m => m.content && !m.streaming)
    .slice(0, -1)
    .map(m => ({ role: m.role, content: m.content }))

  try {
    const authStore = useAuthStore()
    const res = await fetch('/api/qa/ask-stream', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${authStore.getToken()}`
      },
      body: JSON.stringify({
        question: q,
        documentIds: selectedDocs.value.length ? selectedDocs.value : undefined,
        conversationId: currentConvId.value,
        history,
        useCache: true
      })
    })
    if (!res.ok) throw new Error(`HTTP ${res.status}`)

    const reader = res.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      let idx
      while ((idx = buffer.indexOf('\n\n')) !== -1) {
        const raw = buffer.slice(0, idx)
        buffer = buffer.slice(idx + 2)
        let data = ''
        for (const line of raw.split('\n')) {
          if (line.startsWith('data:')) data = line.slice(5).trim()
        }
        if (!data || data === '[DONE]') continue
        try {
          const obj = JSON.parse(data)
          if (obj.type === 'chunk') {
            assistantMsg.content += obj.content
          } else if (obj.type === 'sources') {
            assistantMsg.sources = obj.sources || []
          }
        } catch {}
      }
      await nextTick(); scrollBottom()
    }

    assistantMsg.streaming = false
    assistantMsg.time = Date.now() - startTime
    if (!assistantMsg.content) {
      assistantMsg.content = '抱歉，暂时无法回答。请确保 AI 服务已启动并配置了 API Key。'
    }
    loadConversations()
  } catch {
    assistantMsg.streaming = false
    assistantMsg.content = '抱歉，暂时无法回答。请确保 AI 服务已启动。'
  } finally {
    streaming.value = false
    await nextTick(); scrollBottom()
  }
}

function extractKeywords(q) {
  return q.split(/[\s,，。？！?!.、；;：:"'""'()（）【】]+/)
    .filter(w => w.length > 1 && !STOP_WORDS.includes(w))
    .slice(0, 5)
}

function groupSources(sources) {
  const groups = {}
  ;(sources || []).forEach(s => {
    const key = s.document_id ?? 'unknown'
    if (!groups[key]) groups[key] = []
    groups[key].push(s)
  })
  return Object.entries(groups)
}

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

function highlight(text, keywords) {
  let html = escapeHtml(text || '')
  ;(keywords || []).forEach(k => {
    const re = new RegExp(escapeRegExp(k), 'gi')
    html = html.replace(re, m => `<mark>${m}</mark>`)
  })
  return html
}

function escapeRegExp(str) {
  return String(str).replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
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
.new-chat-btn { width: 100%; margin-bottom: 16px; background: linear-gradient(135deg, #667eea, #764ba2); border: none; }
.conv-list { display: flex; flex-direction: column; gap: 8px; }
.conv-item { position: relative; padding: 10px 12px; border-radius: 10px; background: #f8f9fc; cursor: pointer; transition: all .2s; }
.conv-item:hover { background: #f0f1ff; }
.conv-item.active { background: #667eea; }
.conv-item.active .conv-title, .conv-item.active .conv-meta { color: #fff; }
.conv-title { font-size: 13px; font-weight: 600; color: #2d3748; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; padding-right: 20px; }
.conv-meta { font-size: 11px; color: #aaa; margin-top: 4px; }
.conv-del { position: absolute; right: 8px; top: 10px; font-size: 14px; color: #bbb; opacity: 0; transition: opacity .2s; }
.conv-item:hover .conv-del { opacity: 1; }
.conv-del:hover { color: #e53e3e; }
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
.msg-text { padding: 12px 16px; border-radius: 14px; font-size: 15px; line-height: 1.65; white-space: pre-wrap; word-break: break-word; }
.msg-row.user .msg-text { background: linear-gradient(135deg, #667eea, #764ba2); color: #fff; border-bottom-right-radius: 4px; }
.msg-row.assistant .msg-text { background: #f4f5f9; color: #2d3748; border-bottom-left-radius: 4px; }
.msg-sources { margin-top: 10px; padding: 12px; background: #fffbeb; border-radius: 10px; font-size: 13px; }
.src-title { font-weight: 600; color: #b45309; margin-bottom: 8px; }
.src-group { margin-bottom: 8px; }
.src-group-name { font-size: 12px; font-weight: 600; color: #92400e; margin-bottom: 4px; }
.src-item { margin-bottom: 6px; padding: 8px; background: #fff; border-radius: 6px; }
.src-score { font-size: 11px; color: #92400e; }
.src-text { color: #555; margin-top: 2px; line-height: 1.5; }
.src-text :deep(mark) { background: #fde68a; padding: 0 2px; border-radius: 2px; }
.msg-meta { font-size: 11px; color: #aaa; margin-top: 6px; text-align: right; }
.stream-badge { color: #667eea; }
.cache-badge { display: inline-block; margin-left: 6px; padding: 2px 8px; background: #d1fae5; color: #065f46; border-radius: 10px; font-size: 10px; }
.think-dots { display: flex; gap: 6px; padding: 14px 16px; }
.think-dots span { width: 8px; height: 8px; border-radius: 50%; background: #667eea; animation: bounce 1.4s infinite ease-in-out both; }
.think-dots span:nth-child(1) { animation-delay: -.32s; }
.think-dots span:nth-child(2) { animation-delay: -.16s; }
@keyframes bounce { 0%,80%,100% { transform: scale(0); } 40% { transform: scale(1); } }
.chat-input-bar { display: flex; gap: 12px; padding: 16px 20px; border-top: 1px solid #eef0f5; background: #fafbfc; }
.chat-input-bar .el-input { flex: 1; }
</style>
