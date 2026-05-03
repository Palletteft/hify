<script setup lang="ts">
import { ref } from 'vue'
import { ElMessageBox, ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import HifyTable from '@/components/HifyTable.vue'
import type { Column } from '@/components/HifyTable.vue'
import { notifySuccess } from '@/utils/notify'
import { type McpServerItem, type McpToolItem, getMcpList, createMcp, updateMcp, deleteMcp, testMcp, getMcpTools } from '@/api/mcp'

const tableRef = ref<InstanceType<typeof HifyTable>>()
const dialogVisible = ref(false)
const editId = ref<number | null>(null)
const form = ref({ name: '', description: '', serverType: 'sse', url: '', command: '', args: '' })

const toolVisible = ref(false)
const toolServerName = ref('')
const tools = ref<McpToolItem[]>([])

const testingId = ref<number | null>(null)

const columns: Column<McpServerItem>[] = [
  { label: '名称', prop: 'name', minWidth: 150 },
  { label: '类型', slot: 'type', width: 90 },
  { label: 'URL / Command', slot: 'endpoint', minWidth: 200 },
  { label: '状态', slot: 'status', width: 80, align: 'center' },
  { label: '创建时间', slot: 'createdAt', minWidth: 170 },
  { label: '操作', slot: 'actions', width: 200, align: 'center' },
]

function handleCreate() {
  editId.value = null
  form.value = { name: '', description: '', serverType: 'sse', url: '', command: '', args: '' }
  dialogVisible.value = true
}

function handleEdit(row: McpServerItem) {
  editId.value = row.id
  form.value = { name: row.name, description: row.description || '', serverType: row.serverType, url: row.url || '', command: row.command || '', args: row.args || '' }
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!form.value.name.trim()) return
  const data: any = { name: form.value.name, description: form.value.description, serverType: form.value.serverType }
  if (form.value.serverType === 'sse') { data.url = form.value.url }
  else { data.command = form.value.command; data.args = form.value.args }
  if (editId.value) { await updateMcp(editId.value, data); notifySuccess('更新成功') }
  else { await createMcp(data); notifySuccess('创建成功') }
  dialogVisible.value = false; tableRef.value?.refresh()
}

async function handleDelete(row: McpServerItem) {
  try { await ElMessageBox.confirm(`确定删除「${row.name}」吗？`, '确认操作', { type:'warning', confirmButtonText:'确定删除', cancelButtonText:'取消' }); await deleteMcp(row.id); notifySuccess('已删除'); tableRef.value?.refresh() }
  catch { /* cancel */ }
}

async function handleTest(row: McpServerItem) {
  testingId.value = row.id
  try {
    const res = await testMcp(row.id)
    if (res.success) notifySuccess(`连接成功，发现 ${res.toolCount || 0} 个工具`)
    else ElMessage.error(`连接失败: ${res.error}`)
    tableRef.value?.refresh()
  } catch { ElMessage.error('连接失败') }
  finally { testingId.value = null }
}

async function showTools(row: McpServerItem) {
  toolServerName.value = row.name
  tools.value = await getMcpTools(row.id)
  toolVisible.value = true
}
</script>

<template>
  <div class="page-wrap">
    <PageHeader title="MCP 管理" description="管理 MCP Server 和工具。Agent 绑定工具后，对话中 LLM 可自动调用。">
      <template #actions><el-button type="primary" @click="handleCreate">新建 Server</el-button></template>
    </PageHeader>

    <el-card class="table-card">
      <HifyTable ref="tableRef" :columns="columns" :api="getMcpList" :page-size="10">
        <template #type="{ row }"><el-tag size="small">{{ (row as McpServerItem).serverType === 'sse' ? 'SSE' : (row as McpServerItem).serverType }}</el-tag></template>
        <template #endpoint="{ row }">
          <span class="mono">{{ (row as McpServerItem).url || ((row as McpServerItem).command + ' ' + ((row as McpServerItem).args || '')) }}</span>
        </template>
        <template #status="{ row }"><el-tag size="small" :type="(row as McpServerItem).status === 1 ? 'success' : 'info'">{{ (row as McpServerItem).status === 1 ? '启用' : '停用' }}</el-tag></template>
        <template #createdAt="{ row }"><span class="mono">{{ (row as McpServerItem).createdAt?.replace('T',' ').substring(0,19) }}</span></template>
        <template #actions="{ row }">
          <el-button link size="small" type="primary" :loading="testingId === (row as McpServerItem).id" @click="handleTest(row as McpServerItem)">测试</el-button>
          <el-button link size="small" type="primary" @click="showTools(row as McpServerItem)">工具</el-button>
          <el-button link size="small" type="primary" @click="handleEdit(row as McpServerItem)">编辑</el-button>
          <el-button link size="small" type="danger" @click="handleDelete(row as McpServerItem)">删除</el-button>
        </template>
      </HifyTable>
    </el-card>

    <!-- 新建/编辑 -->
    <el-dialog v-model="dialogVisible" :title="editId ? '编辑 Server' : '新建 Server'" width="500px">
      <el-form :model="form" label-position="top">
        <el-form-item label="名称" required><el-input v-model="form.name" placeholder="如：Refund MCP" maxlength="64" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" placeholder="一句话描述" maxlength="256" /></el-form-item>
        <el-form-item label="类型" required>
          <el-select v-model="form.serverType" style="width:100%">
            <el-option label="SSE (HTTP 服务)" value="sse" />
            <el-option label="Stdio (命令行)" value="stdio" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.serverType === 'sse'" label="URL" required><el-input v-model="form.url" placeholder="http://localhost:8091" /></el-form-item>
        <template v-else>
          <el-form-item label="Command" required><el-input v-model="form.command" placeholder="npx" /></el-form-item>
          <el-form-item label="Args"><el-input v-model="form.args" placeholder="-y @anthropic/mcp-server-database" /></el-form-item>
        </template>
      </el-form>
      <template #footer><el-button @click="dialogVisible=false">取消</el-button><el-button type="primary" :disabled="!form.name.trim()" @click="handleSubmit">{{ editId ? '保存' : '创建' }}</el-button></template>
    </el-dialog>

    <!-- 工具弹窗 -->
    <el-dialog v-model="toolVisible" :title="toolServerName + ' — 工具列表'" width="600px">
      <el-table :data="tools" empty-text="暂无工具，请先点击测试连接" size="small">
        <el-table-column prop="name" label="名称" width="180" />
        <el-table-column prop="description" label="描述" min-width="300">
          <template #default="{ row }">{{ row.description || '-' }}</template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<style scoped>
.page-wrap { height: 100%; overflow-y: auto; padding: var(--space-lg); }
.table-card { border-radius: var(--card-radius); }
.mono { font-family: var(--font-mono); font-size: 12px; color: var(--text-secondary); }
</style>
