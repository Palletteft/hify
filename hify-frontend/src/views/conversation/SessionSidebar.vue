<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessageBox } from 'element-plus'
import { Plus, Search, Delete, ChatDotRound } from '@element-plus/icons-vue'
import { getSessionList, deleteSession, createSession, type SessionItem } from '@/api/session'
import { getAgentList, type AgentItem } from '@/api/agent'
import { getKbList, type KnowledgeBaseItem } from '@/api/knowledge'
import { getWorkflowList, type WorkflowItem } from '@/api/workflow'

const emit = defineEmits<{ select: [id: number] }>()
const props = defineProps<{ activeId: number | null }>()

const sessions = ref<SessionItem[]>([])
const search = ref('')
const agentVisible = ref(false)
const agents = ref<AgentItem[]>([])
const kbs = ref<KnowledgeBaseItem[]>([])
const wfs = ref<WorkflowItem[]>([])
const selectedAgentId = ref<number | null>(null)
const selectedKbId = ref<number | null>(null)
const selectedWfId = ref<number | null>(null)
const newTitle = ref('')

const filtered = computed(() => {
  if (!search.value) return sessions.value
  const q = search.value.toLowerCase()
  return sessions.value.filter(s => s.title?.toLowerCase().includes(q))
})

async function load() {
  const res = await getSessionList(1, 50)
  sessions.value = res.records
}

async function handleNew() {
  const [agentRes, kbRes, wfRes] = await Promise.all([
    getAgentList(1, 50),
    getKbList(1, 50),
    getWorkflowList(1, 50),
  ])
  agents.value = agentRes.records.filter(a => a.status === 'active')
  kbs.value = kbRes.records.filter(k => k.status === 'active')
  wfs.value = wfRes.records.filter(w => w.status === 'published')
  selectedAgentId.value = agents.value[0]?.id ?? null
  selectedKbId.value = null
  selectedWfId.value = null
  newTitle.value = ''
  agentVisible.value = true
}

async function handleCreate() {
  if (!selectedAgentId.value) return
  const title = newTitle.value.trim() || undefined
  const kbId = selectedKbId.value || undefined
  const wfId = selectedWfId.value || undefined
  const s = await createSession(selectedAgentId.value, title, kbId, wfId)
  agentVisible.value = false
  await load()
  emit('select', s.id)
}

async function handleDelete(id: number, title: string) {
  try {
    await ElMessageBox.confirm(`确定删除「${title}」吗？`, '删除会话', { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' })
    await deleteSession(id)
    await load()
    if (props.activeId === id) emit('select', 0)
  } catch { /* cancel */ }
}

onMounted(load)
</script>

<template>
  <div class="sidebar">
    <el-button type="primary" class="new-btn" @click="handleNew">
      <el-icon><Plus /></el-icon>新对话
    </el-button>

    <el-input v-model="search" placeholder="搜索..." :prefix-icon="Search" size="small" clearable class="search-box" />

    <div class="list">
      <div v-for="s in filtered" :key="s.id"
        :class="['item', { active: s.id === activeId }]"
        @click="emit('select', s.id)">
        <div class="item-main">
          <el-icon class="item-icon"><ChatDotRound /></el-icon>
          <div class="item-info">
            <div class="item-title">{{ s.title }}</div>
            <div class="item-meta">{{ s.messageCount || 0 }} 条消息</div>
          </div>
        </div>
        <el-button class="item-del" link size="small" @click.stop="handleDelete(s.id, s.title || '')">
          <el-icon><Delete /></el-icon>
        </el-button>
      </div>
      <div v-if="!filtered.length" class="empty">暂无会话</div>
    </div>

    <!-- 新建会话弹窗 -->
    <el-dialog v-model="agentVisible" title="新建对话" width="360px">
      <el-input v-model="newTitle" placeholder="对话名称（可选）" style="margin-bottom:12px" maxlength="64" clearable />
      <el-select v-model="selectedAgentId" placeholder="选择 Agent" style="width:100%;margin-bottom:12px">
        <el-option v-for="a in agents" :key="a.id" :label="a.name" :value="a.id">
          <span>{{ a.name }}</span>
          <span style="float:right;color:var(--text-tertiary);font-size:12px">{{ a.modelName }}</span>
        </el-option>
      </el-select>
      <el-select v-model="selectedKbId" placeholder="知识库（可选，覆盖 Agent 默认）" style="width:100%;margin-bottom:12px" clearable>
        <el-option label="不绑定" :value="null" />
        <el-option v-for="k in kbs" :key="k.id" :label="k.name" :value="k.id" />
      </el-select>
      <el-select v-model="selectedWfId" placeholder="工作流（可选）" style="width:100%" clearable>
        <el-option label="不绑定" :value="null" />
        <el-option v-for="w in wfs" :key="w.id" :label="w.name" :value="w.id" />
      </el-select>
      <template #footer>
        <el-button @click="agentVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!selectedAgentId" @click="handleCreate">开始对话</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.sidebar { display: flex; flex-direction: column; flex: 1; min-height: 0; background: var(--bg-surface); border-right: 1px solid var(--border-light); }
.new-btn { margin: 12px 12px 6px; }
.search-box { margin: 0 12px 10px; width: auto; }
.list { flex: 1; overflow-y: auto; }
.item {
  display: flex; align-items: center; justify-content: space-between;
  padding: 12px; margin: 0 4px; border-radius: var(--radius-md);
  cursor: pointer; transition: background var(--transition-fast);
}
.item:hover { background: var(--bg-hover); }
.item.active { background: var(--bg-active); }
.item-main { display: flex; align-items: center; gap: 10px; min-width: 0; flex: 1; }
.item-icon { color: var(--text-tertiary); flex-shrink: 0; }
.item-info { min-width: 0; }
.item-title { font-size: 14px; font-weight: 500; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.item-meta { font-size: 12px; color: var(--text-tertiary); margin-top: 2px; }
.item-del { opacity: 0; transition: opacity var(--transition-fast); }
.item:hover .item-del { opacity: 1; }
.empty { text-align: center; padding: 40px 20px; color: var(--text-tertiary); font-size: 13px; }
</style>
