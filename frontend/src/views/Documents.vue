<template>
  <Layout>
    <div class="docs">
      <div class="page-header">
        <div>
          <h1>文档管理</h1>
          <p>上传和管理您的知识文档，系统会自动解析并向量化处理</p>
        </div>
        <el-button type="primary" size="large" round @click="showUpload = true">
          <el-icon><Plus /></el-icon> 上传文档
        </el-button>
      </div>

      <div class="table-card">
        <el-table :data="documents" stripe style="width:100%" empty-text="暂无文档，请上传">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="originalFilename" label="文件名" min-width="200">
            <template #default="{ row }">
              <div class="file-cell">
                <el-icon :size="20" color="#667eea"><Document /></el-icon>
                <span>{{ row.originalFilename }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="大小" width="110">
            <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
          </el-table-column>
          <el-table-column label="向量化状态" width="130">
            <template #default="{ row }">
              <el-tag :type="statusMap[row.vectorStatus]?.type" effect="light" round size="small">
                {{ statusMap[row.vectorStatus]?.text || row.vectorStatus }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="上传时间" width="180">
            <template #default="{ row }">{{ row.createdAt?.substring(0, 19).replace('T',' ') }}</template>
          </el-table-column>
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="editDoc(row)"><el-icon><Edit /></el-icon> 编辑</el-button>
              <el-popconfirm title="确定删除该文档？" @confirm="delDoc(row)">
                <template #reference>
                  <el-button link type="danger" size="small"><el-icon><Delete /></el-icon> 删除</el-button>
                </template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <el-dialog v-model="showUpload" title="上传文档" width="520px" destroy-on-close>
        <el-upload class="upload-area" drag :action="'/api/documents/upload'" :headers="uploadHeaders" :before-upload="beforeUpload" :on-success="onSuccess" :on-error="onError" :limit="5" :file-list="[]">
          <el-icon :size="56" color="#667eea"><Upload /></el-icon>
          <div class="upload-text">拖拽文件到此处，或 <em>点击上传</em></div>
          <div class="upload-tip">支持 PDF、Word（.doc/.docx）、TXT 格式，单文件最大 50MB</div>
        </el-upload>
      </el-dialog>

      <el-dialog v-model="showEdit" title="编辑文档描述" width="460px" destroy-on-close>
        <el-input v-model="editForm.description" type="textarea" :rows="4" placeholder="请输入文档描述" />
        <template #footer>
          <el-button @click="showEdit = false">取消</el-button>
          <el-button type="primary" @click="saveEdit">保存</el-button>
        </template>
      </el-dialog>
    </div>
  </Layout>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { documentApi } from '@/api'
import { Upload, Plus, Document, Edit, Delete } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import Layout from '@/components/Layout.vue'

const authStore = useAuthStore()
const documents = ref([])
const showUpload = ref(false)
const showEdit = ref(false)
const editForm = reactive({ id: null, description: '' })

const uploadHeaders = computed(() => ({ Authorization: `Bearer ${authStore.getToken()}` }))

const statusMap = {
  pending: { type: 'warning', text: '处理中' },
  completed: { type: 'success', text: '已完成' },
  failed: { type: 'danger', text: '失败' }
}

onMounted(() => loadDocs())

async function loadDocs() {
  try { const res = await documentApi.list(); documents.value = res.data } catch { ElMessage.error('加载文档列表失败') }
}

function formatSize(b) {
  if (!b) return '0 B'
  const u = ['B','KB','MB','GB']; const i = Math.floor(Math.log(b) / Math.log(1024))
  return (b / Math.pow(1024, i)).toFixed(1) + ' ' + u[i]
}

function beforeUpload(file) {
  const ok = ['.pdf','.doc','.docx','.txt'].some(e => file.name.toLowerCase().endsWith(e))
  if (!ok) { ElMessage.error('仅支持 PDF、Word、TXT 格式'); return false }
  if (file.size > 50 * 1024 * 1024) { ElMessage.error('文件不能超过 50MB'); return false }
  return true
}

function onSuccess() { ElMessage.success('上传成功，正在处理中...'); showUpload.value = false; loadDocs() }
function onError() { ElMessage.error('上传失败') }

function editDoc(doc) { editForm.id = doc.id; editForm.description = doc.description || ''; showEdit.value = true }

async function saveEdit() {
  try { await documentApi.update(editForm.id, editForm.description); ElMessage.success('已更新'); showEdit.value = false; loadDocs() }
  catch { ElMessage.error('更新失败') }
}

async function delDoc(doc) {
  try { await documentApi.delete(doc.id); ElMessage.success('已删除'); loadDocs() }
  catch { ElMessage.error('删除失败') }
}
</script>

<style scoped>
.docs { max-width: 1300px; margin: 0 auto; }
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 24px; }
.page-header h1 { font-size: 24px; font-weight: 700; color: #1a1a2e; margin: 0 0 4px; }
.page-header p { color: #8899aa; font-size: 14px; margin: 0; }
.table-card { background: #fff; border-radius: 16px; padding: 8px; box-shadow: 0 2px 12px rgba(0,0,0,.04); }
.file-cell { display: flex; align-items: center; gap: 10px; }
.upload-area { text-align: center; padding: 20px 0; }
.upload-text { font-size: 15px; color: #555; margin-top: 12px; }
.upload-text em { color: #667eea; font-style: normal; }
.upload-tip { font-size: 12px; color: #bbb; margin-top: 8px; }
</style>
