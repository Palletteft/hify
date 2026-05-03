<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { getDocList, getKbList, type KnowledgeDocumentItem, type KnowledgeBaseItem } from '@/api/knowledge'
import { notifySuccess } from '@/utils/notify'

const route = useRoute()
const router = useRouter()
const kbId = Number(route.params.id)
const kb = ref<KnowledgeBaseItem | null>(null)
const docs = ref<KnowledgeDocumentItem[]>([])
const uploading = ref(false)

async function load() {
  const res = await getDocList(kbId, 1, 50)
  docs.value = res.records
}

async function loadKb() {
  const res = await getKbList(1, 50)
  kb.value = res.records.find(k => k.id === kbId) ?? null
}

async function handleUpload(file: File) {
  const form = new FormData()
  form.append('file', file)
  uploading.value = true
  try {
    const resp = await fetch(`/api/v1/knowledge-bases/${kbId}/documents`, { method: 'POST', body: form })
    if (!resp.ok) throw new Error('Upload failed')
    notifySuccess('上传成功，正在处理...')
    setTimeout(load, 2000)
  } catch (e: any) {
    ElMessage.error(e.message || '上传失败')
  } finally { uploading.value = false }
}

function handleDelete(doc: KnowledgeDocumentItem) {
  ElMessageBox.confirm(`确定删除「${doc.fileName}」吗？`, '确认操作', {
    type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消',
  }).then(async () => {
    await fetch(`/api/v1/knowledge-bases/${kbId}/documents/${doc.id}`, { method: 'DELETE' })
    notifySuccess('已删除')
    load()
  }).catch(() => {})
}

function statusTag(s: string) {
  const map: Record<string, { type: string; text: string }> = {
    uploading: { type: 'info', text: '上传中' },
    processing: { type: 'warning', text: '处理中' },
    completed: { type: 'success', text: '已完成' },
    error: { type: 'danger', text: '失败' },
  }
  return map[s] || { type: 'info', text: s }
}

function goBack() { router.push('/knowledge-bases') }

onMounted(() => { load(); loadKb() })
</script>

<template>
  <div class="page-wrap">
    <div class="top-bar">
      <div>
        <el-button link size="small" @click="goBack">← 返回知识库列表</el-button>
        <h2 style="margin:4px 0 0">{{ kb?.name || '加载中...' }}</h2>
        <p style="color:var(--text-tertiary);font-size:13px;margin:0">上传文档，系统自动解析并向量化</p>
      </div>
    </div>

    <el-upload
      :auto-upload="false"
      :show-file-list="false"
      accept=".pdf,.txt,.md"
      :on-change="(f: any) => handleUpload(f.raw)"
      style="margin:16px 0"
    >
      <el-button type="primary" :loading="uploading">
        {{ uploading ? '上传中...' : '上传文档' }}
      </el-button>
      <span style="margin-left:8px;color:var(--text-tertiary);font-size:12px">支持 PDF、TXT、MD，最大 5MB</span>
    </el-upload>

    <el-table :data="docs" empty-text="暂无文档，请上传" style="width:100%">
      <el-table-column prop="fileName" label="文件名" min-width="200" />
      <el-table-column prop="fileType" label="类型" width="80" />
      <el-table-column label="大小" width="100">
        <template #default="{ row }">
          {{ row.fileSize ? (row.fileSize / 1024).toFixed(1) + ' KB' : '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="chunkCount" label="分块数" width="80" align="center" />
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTag(row.status).type as any" size="small">
            {{ statusTag(row.status).text }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="上传时间" width="170">
        <template #default="{ row }">{{ row.createdAt?.replace('T', ' ').substring(0, 19) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="80" align="center">
        <template #default="{ row }">
          <el-button type="danger" link size="small" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<style scoped>
.page-wrap { height: 100%; overflow-y: auto; padding: var(--space-lg); }
.top-bar { display: flex; align-items: flex-start; justify-content: space-between; }
</style>
