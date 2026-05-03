<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import HifyTable from '@/components/HifyTable.vue'
import type { Column } from '@/components/HifyTable.vue'
import { notifySuccess } from '@/utils/notify'
import { type KnowledgeBaseItem, getKbList, createKb, updateKb, deleteKb } from '@/api/knowledge'

const router = useRouter()
const tableRef = ref<InstanceType<typeof HifyTable>>()
const dialogVisible = ref(false)
const editId = ref<number | null>(null)
const form = ref({ name: '', description: '' })

const columns: Column<KnowledgeBaseItem>[] = [
  { label: '名称', prop: 'name', minWidth: 150 },
  { label: '描述', prop: 'description', minWidth: 200 },
  { label: '状态', slot: 'status', width: 90, align: 'center' },
  { label: '创建时间', slot: 'createdAt', width: 170 },
  { label: '操作', slot: 'actions', width: 180, align: 'center' },
]

function handleCreate() {
  editId.value = null
  form.value = { name: '', description: '' }
  dialogVisible.value = true
}

function handleEdit(row: KnowledgeBaseItem) {
  editId.value = row.id
  form.value = { name: row.name, description: row.description || '' }
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!form.value.name.trim()) return
  if (editId.value) {
    await updateKb(editId.value, form.value)
    notifySuccess('更新成功')
  } else {
    await createKb(form.value)
    notifySuccess('创建成功')
  }
  dialogVisible.value = false
  tableRef.value?.refresh()
}

async function handleDelete(row: KnowledgeBaseItem) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.name}」吗？`, '确认操作', {
      type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消',
    })
    await deleteKb(row.id)
    notifySuccess('已删除')
    tableRef.value?.refresh()
  } catch { /* cancel */ }
}

function goDocs(id: number) {
  router.push(`/knowledge-bases/${id}/documents`)
}
</script>

<template>
  <div class="page-wrap">
  <PageHeader title="知识库管理" description="创建知识库，上传文档。Agent 绑定后自动启用 RAG 检索增强。">
    <template #actions>
      <el-button type="primary" @click="handleCreate">新建知识库</el-button>
    </template>
  </PageHeader>

  <el-card class="table-card">
    <HifyTable ref="tableRef" :columns="columns" :api="getKbList" :page-size="10">
      <template #status="{ row }">
        <el-tag size="small" :type="(row as KnowledgeBaseItem).status === 'active' ? 'success' : 'info'">
          {{ (row as KnowledgeBaseItem).status === 'active' ? '启用' : '停用' }}
        </el-tag>
      </template>
      <template #createdAt="{ row }">
        <span class="mono">{{ (row as KnowledgeBaseItem).createdAt?.replace('T', ' ').substring(0, 19) }}</span>
      </template>
      <template #actions="{ row }">
        <el-button type="primary" link size="small" @click="goDocs((row as KnowledgeBaseItem).id)">文档</el-button>
        <el-button type="primary" link size="small" @click="handleEdit(row as KnowledgeBaseItem)">编辑</el-button>
        <el-button type="danger" link size="small" @click="handleDelete(row as KnowledgeBaseItem)">删除</el-button>
      </template>
    </HifyTable>
  </el-card>

  <el-dialog v-model="dialogVisible" :title="editId ? '编辑知识库' : '新建知识库'" width="440px" :close-on-click-modal="false">
    <el-form :model="form" label-position="top">
      <el-form-item label="名称" required>
        <el-input v-model="form.name" placeholder="如：产品手册" maxlength="128" />
      </el-form-item>
      <el-form-item label="描述">
        <el-input v-model="form.description" type="textarea" :rows="3" placeholder="可选，说明知识库的用途和内容范围" maxlength="512" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :disabled="!form.name.trim()" @click="handleSubmit">
        {{ editId ? '保存' : '创建' }}
      </el-button>
    </template>
  </el-dialog>
  </div>
</template>

<style scoped>
.page-wrap { height: 100%; overflow-y: auto; padding: var(--space-lg); }
.table-card { border-radius: var(--card-radius); }
.mono { font-family: var(--font-mono); font-size: 12px; color: var(--text-secondary); }
</style>
