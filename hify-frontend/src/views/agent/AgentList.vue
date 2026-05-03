<script setup lang="ts">
import { ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import { Setting, Cpu, Promotion, Connection, Plus } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import HifyTable from '@/components/HifyTable.vue'
import type { Column } from '@/components/HifyTable.vue'
import HifyFormDialog from '@/components/HifyFormDialog.vue'
import { notifySuccess } from '@/utils/notify'
import {
  type AgentItem, type AgentCreateReq,
  getAgentList, createAgent, updateAgent, deleteAgent,
} from '@/api/agent'
import { getProviderList } from '@/api/provider'
import { getModelConfigs, type ModelConfigItem } from '@/api/model-config'
import { getKbList, type KnowledgeBaseItem } from '@/api/knowledge'
import { getMcpTools, type McpToolItem } from '@/api/mcp'
import { getMcpList } from '@/api/mcp'

// ---- 列表 ----
const tableRef = ref<InstanceType<typeof HifyTable>>()

const columns: Column<AgentItem>[] = [
  { label: '名称', prop: 'name', minWidth: 140 },
  { label: '模型', slot: 'model', minWidth: 200 },
  { label: '知识库', slot: 'kb', minWidth: 120 },
  { label: '工具', slot: 'tools', minWidth: 70, align: 'center' },
  { label: '状态', slot: 'enabled', minWidth: 80, align: 'center' },
  { label: '创建时间', slot: 'createdAt', minWidth: 170 },
  { label: '操作', slot: 'actions', minWidth: 140, align: 'center' },
]

async function handleDelete(row: AgentItem) {
  try {
    await ElMessageBox.confirm(
      `确定删除「${row.name}」吗？删除后关联的对话也将无法使用该 Agent。`,
      '确认操作',
      { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' },
    )
    await deleteAgent(row.id)
    notifySuccess('已删除')
    tableRef.value?.refresh()
  } catch { /* 取消 */ }
}

// ---- 模型分组 ----
interface GroupedModel { providerName: string; providerType: string; models: ModelConfigItem[] }
const modelGroups = ref<GroupedModel[]>([])

async function loadModelGroups() {
  if (modelGroups.value.length > 0) return
  const res = await getProviderList(1, 50)
  const active = res.records.filter(p => p.status === 'active')
  const groups: GroupedModel[] = []
  for (const p of active) {
    const models = await getModelConfigs(p.id)
    if (models.length > 0) groups.push({ providerName: p.name, providerType: p.type, models })
  }
  modelGroups.value = groups
}

const tempMarks = { 0: '0', 0.5: '0.5', 1: '1' }

// ---- 表单 ----
const dialogVisible = ref(false)
const dialogRef = ref<InstanceType<typeof HifyFormDialog>>()
const editId = ref<number | null>(null)
const kbs = ref<KnowledgeBaseItem[]>([])

async function loadKbs() {
  const res = await getKbList(1, 50)
  kbs.value = res.records.filter(k => k.status === 'active')
}

interface FormState {
  name: string; description: string; systemPrompt: string
  modelId: number | null; knowledgeId: number | null
  temperature: number; maxTokens: number; maxContextTurns: number
  selectedToolIds: number[]
}
const form = ref<FormState>(freshForm())
const mcpTools = ref<McpToolItem[]>([])
const mcpServers = ref<{id:number,name:string}[]>([])

async function loadMcpTools() {
  const [servers, toolsList] = await Promise.all([
    getMcpList(1, 50).then(r => r.records.filter(s => s.status === 1)),
    (async () => { const all: McpToolItem[] = []; const sl = await getMcpList(1, 50); for (const s of sl.records) if (s.status===1) { const t = await getMcpTools(s.id); all.push(...t) } return all })()
  ])
  mcpServers.value = servers
  mcpTools.value = toolsList
}

function freshForm(): FormState {
  return { name: '', description: '', systemPrompt: '', modelId: null, knowledgeId: null, temperature: 0.7, maxTokens: 4096, maxContextTurns: 20, selectedToolIds: [] }
}

function handleCreate() {
  editId.value = null
  form.value = freshForm()
  loadModelGroups()
  loadKbs()
  loadMcpTools()
  dialogRef.value?.open()
}

async function handleEdit(row: AgentItem) {
  editId.value = row.id
  loadModelGroups()
  loadKbs()
  loadMcpTools()
  let p: Record<string, number> = {}
  try { p = JSON.parse(row.paramsJson || '{}') } catch { }
  // load existing tool bindings
  let existingToolIds: number[] = []
  try { const r = await fetch(`/api/v1/agents/${row.id}/tools`); const j = await r.json(); existingToolIds = j.data || [] } catch {}
  form.value = {
    name: row.name,
    description: row.description || '',
    systemPrompt: row.systemPrompt || '',
    modelId: row.modelId,
    knowledgeId: row.knowledgeId,
    temperature: p.temperature ?? 0.7,
    maxTokens: p.max_tokens ?? 4096,
    maxContextTurns: p.max_context_turns ?? 20,
    selectedToolIds: existingToolIds,
  }
  dialogRef.value?.open()
}

async function handleSubmit(_f: Record<string, unknown>, done: () => void) {
  const m = form.value
  const data: AgentCreateReq = {
    name: m.name,
    description: m.description,
    systemPrompt: m.systemPrompt,
    modelId: m.modelId!,
    knowledgeId: m.knowledgeId ?? null,
    paramsJson: JSON.stringify({ temperature: m.temperature, max_tokens: m.maxTokens, max_context_turns: m.maxContextTurns }),
  }
  try {
    let agentId: number
    if (editId.value) { const r = await updateAgent(editId.value, data); agentId = r.id; notifySuccess('更新成功') }
    else { const r = await createAgent(data); agentId = r.id; notifySuccess('创建成功') }
    // bind tools (always sync, including empty to clear)
    await fetch(`/api/v1/agents/${agentId}/tools`, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(m.selectedToolIds) })
    done()
    tableRef.value?.refresh()
  } catch { /* handled */ }
}
</script>

<template>
  <div class="page-wrap">
  <PageHeader title="Agent 管理"
    description="创建和管理 AI Agent。配置 System Prompt 定义行为，绑定模型选择能力，关联 MCP 工具扩展技能。">
    <template #actions>
      <el-button type="primary" @click="handleCreate">
        <el-icon style="margin-right:4px"><Plus /></el-icon>新增 Agent
      </el-button>
    </template>
  </PageHeader>

  <el-card class="table-card">
    <HifyTable ref="tableRef" :columns="columns" :api="getAgentList" :page-size="10">

      <template #model="{ row }">
        <div class="model-cell">
          <span class="mono">{{ (row as AgentItem).modelName }}</span>
          <span class="provider-tag">{{ (row as AgentItem).providerName }}</span>
        </div>
      </template>

      <template #kb="{ row }">
        <span v-if="(row as AgentItem).knowledgeBaseName">{{ (row as AgentItem).knowledgeBaseName }}</span>
        <span v-else style="color:var(--text-tertiary)">-</span>
      </template>

      <template #tools="{ row }">
        <el-tooltip :content="`${(row as AgentItem).toolCount} 个工具`" placement="top">
          <span class="tool-badge">{{ (row as AgentItem).toolCount || 0 }}</span>
        </el-tooltip>
      </template>

      <template #enabled="{ row }">
        <el-tag size="small" effect="plain"
          :type="(row as AgentItem).status === 'active' ? 'success' : 'info'">
          {{ (row as AgentItem).status === 'active' ? '启用' : '停用' }}
        </el-tag>
      </template>

      <template #createdAt="{ row }">
        <span class="mono">{{ (row as AgentItem).createdAt?.replace('T', ' ').substring(0, 19) }}</span>
      </template>

      <template #actions="{ row }">
        <el-button type="primary" link size="small" @click="handleEdit(row as AgentItem)">编辑</el-button>
        <el-button type="danger" link size="small" @click="handleDelete(row as AgentItem)">删除</el-button>
      </template>
    </HifyTable>
  </el-card>

  <!-- =========================== 表单弹窗 =========================== -->
  <HifyFormDialog ref="dialogRef" v-model="dialogVisible" :title="editId ? '编辑 Agent' : '新增 Agent'" :width="640" @submit="handleSubmit">
    <template #default="{}">
      <div class="form-wrapper">

        <!-- 基础信息 -->
        <div class="form-section">
          <div class="section-head"><el-icon><Setting /></el-icon>基础信息</div>
          <el-form-item label="名称">
            <el-input v-model="form.name" placeholder="给 Agent 起个名字，如「代码助手」" size="large" />
          </el-form-item>
          <el-form-item label="描述">
            <el-input v-model="form.description" type="textarea" :rows="2"
              placeholder="一句话说明它的职责，如「负责审查代码质量和安全性，给出优化建议」" />
          </el-form-item>
          <el-form-item label="知识库">
            <el-select v-model="form.knowledgeId" placeholder="可选，绑定后对话自动检索" style="width:100%" clearable>
              <el-option v-for="k in kbs" :key="k.id" :label="k.name" :value="k.id" />
            </el-select>
          </el-form-item>
        </div>

        <!-- 模型与参数 -->
        <div class="form-section">
          <div class="section-head"><el-icon><Cpu /></el-icon>模型与参数</div>

          <el-form-item label="模型">
            <el-select v-model="form.modelId" placeholder="选择模型" style="width: 100%" size="large">
              <el-option-group
                v-for="g in modelGroups" :key="g.providerName"
                :label="`${g.providerName}  ·  ${g.models.length} 个模型`"
              >
                <el-option v-for="m in g.models" :key="m.id"
                  :label="`${m.displayName || m.modelId}${m.isDefault ? '  (默认)' : ''}`"
                  :value="m.id" />
              </el-option-group>
            </el-select>
            <template v-if="!modelGroups.length">
              <p style="margin-top:6px;color:var(--text-tertiary);font-size:12px">请先在「模型提供商管理」中添加可用的 Provider 和模型。</p>
            </template>
          </el-form-item>

          <el-form-item label="System Prompt">
            <el-input v-model="form.systemPrompt" type="textarea" :rows="6"
              placeholder="定义 Agent 的行为和语调&#10;&#10;示例：&#10;你是一个资深代码审查专家。请遵循以下规则：&#10;1. 只审查代码质量和安全性，不写实现代码&#10;2. 用中文回答，引用具体文件路径和行号&#10;3. 按优先级排列问题：P0 阻断 / P1 重要 / P2 建议" />
          </el-form-item>

          <div class="param-item">
            <div class="param-label">
              <span>Temperature</span>
              <span class="slider-val">{{ form.temperature.toFixed(1) }}</span>
            </div>
            <el-slider v-model="form.temperature" :min="0" :max="1" :step="0.1" :marks="tempMarks" />
            <div class="hint">越低回答越稳定，越高越有创造性。严谨场景用 0.1-0.3，创意场景用 0.7-1.0</div>
          </div>

          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="Max Tokens">
                <el-input-number v-model="form.maxTokens" :min="256" :max="128000" :step="256" style="width:100%" />
                <div class="hint">单次回答最大 token 数</div>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="上下文轮数">
                <el-input-number v-model="form.maxContextTurns" :min="1" :max="100" style="width:100%" />
                <div class="hint">保留最近 N 轮对话历史</div>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 工具绑定 -->
        <div class="form-section">
          <div class="section-head"><el-icon><Connection /></el-icon>工具绑定</div>
          <div v-if="mcpTools.length === 0" class="tool-placeholder">
            <el-empty description="暂无可用 MCP 工具" :image-size="40" />
            <p class="hint" style="text-align:center">请先在「MCP 管理」中添加工具服务器并测试连接</p>
          </div>
          <el-checkbox-group v-else v-model="form.selectedToolIds" class="tool-list">
            <el-checkbox v-for="t in mcpTools" :key="t.id" :value="t.id" :label="t.id">
              <span class="tool-name">{{ t.name }}</span>
              <span class="tool-desc">{{ t.description || '-' }}</span>
            </el-checkbox>
          </el-checkbox-group>
        </div>

      </div>
    </template>
  </HifyFormDialog>
  </div>
</template>

<style scoped>
.page-wrap { height: 100%; overflow-y: auto; padding: var(--space-lg); }
.table-card { border-radius: var(--card-radius); }
.mono { font-family: var(--font-mono); font-size: 12px; color: var(--text-secondary); }

/* ---------- 列表单元格 ---------- */
.model-cell { display: flex; flex-direction: column; gap: 2px; }
.model-cell .mono { font-size: 13px; font-weight: 600; color: var(--text-primary); }
.provider-tag { font-size: 11px; color: var(--text-tertiary); }
.tool-badge {
  display: inline-flex; align-items: center; justify-content: center;
  min-width: 24px; height: 24px; padding: 0 6px;
  border-radius: var(--radius-full);
  background: var(--bg-hover); color: var(--text-secondary);
  font-size: 12px; font-weight: 600; font-family: var(--font-mono);
}

/* ---------- 表单分组 ---------- */
.form-wrapper { display: flex; flex-direction: column; gap: 4px; }
.form-section {
  padding: 16px 0;
  border-bottom: 1px solid var(--border-light);
}
.form-section:last-child { border-bottom: none; }
.section-head {
  display: flex; align-items: center; gap: 8px;
  font-size: 13px; font-weight: 700; color: var(--text-primary);
  text-transform: uppercase; letter-spacing: 0.04em;
  margin-bottom: 12px;
}
.section-head .el-icon { color: var(--color-primary-500); }

.param-item { padding: 8px 0 20px; }
.param-label { display: flex; align-items: center; justify-content: space-between; margin-bottom: 4px; font-size: 14px; color: var(--text-primary); }
.param-item :deep(.el-slider) { margin: 0 8px; }
.slider-val {
  font-family: var(--font-mono); font-size: 14px; font-weight: 700;
  color: var(--color-primary-500); min-width: 32px; text-align: right;
}
.hint { font-size: 12px; color: var(--text-tertiary); line-height: 1.6; margin-top: 14px; }

.tool-placeholder { padding: 8px 0 4px; }
.tool-list { display: flex; flex-direction: column; gap: 8px; }
.tool-list :deep(.el-checkbox) { margin-right: 0; display: flex; align-items: flex-start; }
.tool-name { font-weight: 600; font-size: 13px; }
.tool-desc { display: block; font-size: 12px; color: var(--text-tertiary); margin-top: 1px; }
</style>
