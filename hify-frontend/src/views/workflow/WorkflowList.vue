<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import HifyTable from '@/components/HifyTable.vue'
import type { Column } from '@/components/HifyTable.vue'
import { notifySuccess } from '@/utils/notify'
import { type WorkflowItem, getWorkflowList, getWorkflow, publishWorkflow, deleteWorkflow } from '@/api/workflow'

const router = useRouter()
const tableRef = ref<InstanceType<typeof HifyTable>>()
const detailVisible = ref(false)
const detail = ref<any>(null)

const columns: Column<WorkflowItem>[] = [
  { label: '名称', slot: 'name', minWidth: 150 },
  { label: '描述', prop: 'description', minWidth: 200 },
  { label: '状态', slot: 'status', width: 120, align: 'center' },
  { label: '创建时间', slot: 'createdAt', minWidth: 170 },
  { label: '操作', slot: 'actions', width: 120, align: 'center' },
]

async function handlePublish(row: WorkflowItem) {
  await publishWorkflow(row.id)
  notifySuccess('已发布')
  tableRef.value?.refresh()
}

async function handleDelete(row: WorkflowItem) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.name}」吗？`, '确认操作', {
      type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消',
    })
    await deleteWorkflow(row.id)
    notifySuccess('已删除')
    tableRef.value?.refresh()
  } catch { /* cancel */ }
}

async function showDetail(id: number) {
  detail.value = await getWorkflow(id)
  detailVisible.value = true
}
</script>

<template>
  <div class="page-wrap">
    <PageHeader title="工作流管理" description="创建和管理工作流。Agent 绑定后，对话时自动按工作流执行。">
      <template #actions>
        <el-button type="primary" @click="router.push('/workflows/create')">新建工作流</el-button>
      </template>
    </PageHeader>

    <el-card class="table-card">
      <HifyTable ref="tableRef" :columns="columns" :api="getWorkflowList" :page-size="10">
        <template #name="{ row }">
          <el-button type="primary" link size="small" @click="showDetail((row as WorkflowItem).id)">
            {{ (row as WorkflowItem).name }}
          </el-button>
        </template>
        <template #status="{ row }">
          <el-tag size="small" :type="(row as WorkflowItem).status === 'published' ? 'success' : 'info'">
            {{ (row as WorkflowItem).status === 'published' ? 'PUBLISHED' : 'DRAFT' }}
          </el-tag>
        </template>
        <template #createdAt="{ row }">
          <span class="mono">{{ (row as WorkflowItem).createdAt?.replace('T', ' ').substring(0, 19) }}</span>
        </template>
        <template #actions="{ row }">
          <el-button v-if="(row as WorkflowItem).status === 'draft'" type="primary" link size="small" @click="handlePublish(row as WorkflowItem)">发布</el-button>
          <el-button type="danger" link size="small" @click="handleDelete(row as WorkflowItem)">删除</el-button>
        </template>
      </HifyTable>
    </el-card>

    <el-dialog v-model="detailVisible" title="工作流详情" width="640px">
      <el-descriptions v-if="detail" :column="2" border size="small">
        <el-descriptions-item label="名称">{{ detail.name }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag size="small" :type="detail.status === 'published' ? 'success' : 'info'">
            {{ detail.status === 'published' ? 'PUBLISHED' : 'DRAFT' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="描述" :span="2">{{ detail.description || '-' }}</el-descriptions-item>
        <el-descriptions-item label="节点数">{{ detail.nodes?.length || 0 }}</el-descriptions-item>
        <el-descriptions-item label="连线数">{{ detail.edges?.length || 0 }}</el-descriptions-item>
        <el-descriptions-item label="创建时间" :span="2">{{ detail.createdAt?.replace('T', ' ').substring(0, 19) }}</el-descriptions-item>
      </el-descriptions>
      <div v-if="detail" style="margin-top:12px">
        <div style="font-weight:600;margin-bottom:8px">节点列表</div>
        <el-table :data="detail.nodes" size="small" max-height="300">
          <el-table-column prop="nodeId" label="ID" width="100" />
          <el-table-column prop="type" label="类型" width="80" />
          <el-table-column prop="label" label="标签" min-width="120" />
          <el-table-column prop="configJson" label="配置" min-width="200">
            <template #default="{ row }">{{ row.configJson || '-' }}</template>
          </el-table-column>
        </el-table>
        <div style="font-weight:600;margin:12px 0 8px">连线列表</div>
        <el-table :data="detail.edges" size="small" max-height="200">
          <el-table-column prop="sourceNode" label="从" width="120" />
          <el-table-column prop="targetNode" label="到" width="120" />
          <el-table-column prop="condition" label="条件" width="80">
            <template #default="{ row }">{{ row.condition || '-' }}</template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.page-wrap { height: 100%; overflow-y: auto; padding: var(--space-lg); }
.table-card { border-radius: var(--card-radius); }
.mono { font-family: var(--font-mono); font-size: 12px; color: var(--text-secondary); }
</style>
