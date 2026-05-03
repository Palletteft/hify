<script setup lang="ts">
import { ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import HifyTable from '@/components/HifyTable.vue'
import type { Column } from '@/components/HifyTable.vue'
import HifyFormDialog from '@/components/HifyFormDialog.vue'
import { notifySuccess, notifyError } from '@/utils/notify'
import {
  type ProviderItem, type ProviderCreateReq,
  getProviderList, createProvider, updateProvider, deleteProvider, testConnection,
} from '@/api/provider'
import { getModelConfigs, type ModelConfigItem } from '@/api/model-config'

// ---- 列表 ----
const tableRef = ref<InstanceType<typeof HifyTable>>()
const testingId = ref<number | null>(null)

const columns: Column<ProviderItem>[] = [
  { label: '名称', prop: 'name', minWidth: 140 },
  { label: '类型', slot: 'type', width: 130 },
  { label: 'Base URL', slot: 'baseUrl', minWidth: 220 },
  { label: '健康状态', slot: 'health', width: 100, align: 'center' },
  { label: '模型数', slot: 'modelCount', width: 80, align: 'center' },
  { label: '创建时间', slot: 'createdAt', width: 170 },
  { label: '操作', slot: 'actions', width: 240, align: 'center' },
]

function typeLabel(t: string) {
  return { openai: 'OpenAI', 'openai-compatible': '兼容 OpenAI', claude: 'Claude', ollama: 'Ollama' }[t] ?? t
}
function typeTagType(t: string) {
  return t === 'openai' ? '' : t === 'claude' ? 'warning' : t === 'openai-compatible' ? 'success' : 'info'
}

async function handleDelete(row: ProviderItem) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.name}」吗？`, '确认操作', {
      type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消',
    })
    await deleteProvider(row.id)
    tableRef.value?.refresh()
  } catch { /* 取消或失败 */ }
}

async function handleTest(row: ProviderItem) {
  testingId.value = row.id
  try {
    const res = await testConnection(row.id)
    if (res.success) {
      notifySuccess(`连接成功！发现 ${res.modelCount} 个模型，同步了 ${res.syncedCount} 个`)
    } else {
      notifyError(`连接失败: ${res.errorMessage}`)
    }
    tableRef.value?.refresh()
  } catch { /* interceptor handles */ }
  finally { testingId.value = null }
}

// ---- 新增 / 编辑弹窗 ----
const dialogVisible = ref(false)
const dialogRef = ref<InstanceType<typeof HifyFormDialog>>()
const editId = ref<number | null>(null)

function parseAuth(json: string) {
  try { return JSON.parse(json) } catch { return {} }
}

function handleCreate() {
  editId.value = null
  dialogRef.value?.open()
}

function handleEdit(row: ProviderItem) {
  editId.value = row.id
  const auth = parseAuth(row.authConfig)
  dialogRef.value?.open({ name: row.name, type: row.type, apiKey: auth.apiKey || '', baseUrl: auth.baseUrl || '' })
}

async function handleSubmit(form: Record<string, unknown>, done: () => void) {
  const data = form as unknown as ProviderCreateReq
  try {
    if (editId.value) {
      await updateProvider(editId.value, data)
      notifySuccess('更新成功')
    } else {
      await createProvider(data)
      notifySuccess('创建成功')
    }
    done()
    tableRef.value?.refresh()
  } catch { /* interceptor handles */ }
}

// ---- 模型抽屉 ----
const modelDrawer = ref(false)
const modelDrawerProvider = ref<ProviderItem | null>(null)
const modelDrawerList = ref<ModelConfigItem[]>([])
const modelDrawerLoading = ref(false)
const modelCache = ref<Record<number, ModelConfigItem[]>>({})

async function openModels(row: ProviderItem) {
  modelDrawerProvider.value = row
  modelDrawer.value = true
  if (modelCache.value[row.id]) {
    modelDrawerList.value = modelCache.value[row.id]
    return
  }
  modelDrawerLoading.value = true
  try {
    const list = await getModelConfigs(row.id)
    modelCache.value[row.id] = list
    modelDrawerList.value = list
  } finally {
    modelDrawerLoading.value = false
  }
}
</script>

<template>
  <div class="page-wrap">
  <PageHeader title="模型提供商管理"
    description="管理 OpenAI、Claude、Ollama 等 LLM 提供商的 API 连接配置，测试连通性并自动同步模型。">
    <template #actions>
      <el-button type="primary" @click="handleCreate">新增提供商</el-button>
    </template>
  </PageHeader>

  <el-card class="table-card">
    <HifyTable ref="tableRef" :columns="columns" :api="getProviderList" :page-size="10">

      <!-- 类型 -->
      <template #type="{ row }">
        <el-tag size="small" :type="typeTagType((row as ProviderItem).type)" effect="light">
          {{ typeLabel((row as ProviderItem).type) }}
        </el-tag>
      </template>

      <!-- Base URL -->
      <template #baseUrl="{ row }">
        <span class="mono">{{ parseAuth((row as ProviderItem).authConfig).baseUrl || '-' }}</span>
      </template>

      <!-- 健康状态 -->
      <template #health="{ row }">
        <template v-if="(row as ProviderItem).lastHealthAt">
          <el-tooltip :content="`最后检测: ${(row as ProviderItem).lastHealthAt}\n耗时: ${(row as ProviderItem).lastHealthMs}ms` + ((row as ProviderItem).lastHealthErr ? `\n错误: ${(row as ProviderItem).lastHealthErr}` : '')">
            <el-tag size="small"
              :type="(row as ProviderItem).status === 'active' ? 'success' : (row as ProviderItem).status === 'error' ? 'danger' : 'info'">
              {{ (row as ProviderItem).status === 'active' ? '健康' : (row as ProviderItem).status === 'error' ? '异常' : '未检测' }}
            </el-tag>
          </el-tooltip>
        </template>
        <el-tag v-else size="small" type="info">未检测</el-tag>
      </template>

      <!-- 模型数 -->
      <template #modelCount="{ row }">
        <el-button link type="primary" size="small" @click="openModels(row as ProviderItem)">
          {{ modelCache[(row as ProviderItem).id]?.length ?? '-' }}
        </el-button>
      </template>

      <!-- 创建时间 -->
      <template #createdAt="{ row }">
        <span class="mono">{{ (row as ProviderItem).createdAt?.replace('T', ' ').substring(0, 19) }}</span>
      </template>

      <!-- 操作 -->
      <template #actions="{ row }">
        <el-button link type="primary" size="small" @click="openModels(row as ProviderItem)">模型</el-button>
        <el-button link type="primary" size="small"
          :loading="testingId === (row as ProviderItem).id"
          @click.stop="handleTest(row as ProviderItem)">测试</el-button>
        <el-button link type="primary" size="small" @click="handleEdit(row as ProviderItem)">编辑</el-button>
        <el-button link type="danger" size="small" @click="handleDelete(row as ProviderItem)">删除</el-button>
      </template>
    </HifyTable>
  </el-card>

  <!-- 新增/编辑对话框 -->
  <HifyFormDialog ref="dialogRef" v-model="dialogVisible" title="提供商" @submit="handleSubmit">
    <template #default="{ form }">
      <el-form-item label="名称" prop="name" required>
        <el-input v-model="(form as Record<string,string>).name" placeholder="如 DeepSeek" />
      </el-form-item>
      <el-form-item label="类型" prop="type" required>
        <el-select v-model="(form as Record<string,string>).type" placeholder="选择类型" style="width: 100%">
          <el-option label="OpenAI（原生）" value="openai" />
          <el-option label="OpenAI 兼容" value="openai-compatible" />
          <el-option label="Claude（Anthropic）" value="claude" />
          <el-option label="Ollama（本地）" value="ollama" />
        </el-select>
      </el-form-item>
      <el-form-item label="API Key" prop="apiKey">
        <el-input v-model="(form as Record<string,string>).apiKey" type="password" show-password placeholder="sk-..." />
      </el-form-item>
      <el-form-item label="Base URL" prop="baseUrl">
        <el-input v-model="(form as Record<string,string>).baseUrl" placeholder="https://api.openai.com/v1" />
      </el-form-item>
    </template>
  </HifyFormDialog>

  <!-- 模型抽屉 -->
  <el-drawer v-model="modelDrawer" :title="modelDrawerProvider?.name + ' — 模型列表'" size="420px">
    <div v-if="modelDrawerLoading" style="text-align:center;padding:40px">加载中...</div>
    <div v-else-if="!modelDrawerList.length" style="text-align:center;padding:40px;color:var(--text-tertiary)">
      暂无模型，请先点击「测试」连接供应商
    </div>
    <div v-else class="model-list">
      <div v-for="m in modelDrawerList" :key="m.id" class="model-card">
        <div class="model-name">
          <span class="model-id">{{ m.modelId }}</span>
          <el-tag v-if="m.isDefault" size="small" type="success" effect="plain">默认</el-tag>
          <el-tag v-if="!m.enabled" size="small" type="info" effect="plain">已禁用</el-tag>
        </div>
        <div class="model-meta">
          <span v-if="m.contextWindow">上下文 {{ (m.contextWindow / 1000).toFixed(0) }}K</span>
          <span v-if="m.maxOutputTokens">最大输出 {{ (m.maxOutputTokens / 1000).toFixed(0) }}K tokens</span>
        </div>
      </div>
    </div>
  </el-drawer>
  </div>
</template>

<style scoped>
.page-wrap { height: 100%; overflow-y: auto; padding: var(--space-lg); }
.table-card { border-radius: var(--card-radius); }
.mono { font-family: var(--font-mono); font-size: 12px; color: var(--text-secondary); }

.model-list { display: flex; flex-direction: column; gap: 4px; }
.model-card {
  padding: 12px 16px;
  border-radius: var(--radius-md);
  border: 1px solid var(--border-light);
  background: var(--bg-surface);
}
.model-name { display: flex; align-items: center; gap: 8px; margin-bottom: 4px; }
.model-id { font-family: var(--font-mono); font-weight: 600; color: var(--text-primary); }
.model-meta { display: flex; gap: 16px; font-size: 12px; color: var(--text-secondary); }
</style>
