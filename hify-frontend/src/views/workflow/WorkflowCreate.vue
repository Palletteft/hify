<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createWorkflow } from '@/api/workflow'
import { notifySuccess } from '@/utils/notify'

const EXAMPLE_JSON = `{
  "nodes": [
    {"nodeId":"start","type":"start","label":"开始"},
    {"nodeId":"llm_extract","type":"llm","label":"提取订单号","configJson":"{\\"systemPrompt\\":\\"从用户输入提取订单号。严格只返回纯文本，不要JSON，不要解释，不要多余字符。有订单号就只返回订单号，没有就只返回一个字：无\\",\\"temperature\\":0.0}"},
    {"nodeId":"branch_check","type":"condition","label":"有订单号？","configJson":"{\\"variable\\":\\"llm_extract_output\\",\\"operator\\":\\"not_equals\\",\\"value\\":\\"无\\"}"},
    {"nodeId":"code_query","type":"code","label":"查数据库","configJson":"{\\"language\\":\\"sql\\",\\"code\\":\\"SELECT status, location, eta FROM t_orders WHERE order_no = '{{llm_extract_output}}'\\"}"},
    {"nodeId":"llm_reply","type":"llm","label":"生成回复","configJson":"{\\"systemPrompt\\":\\"把查询结果转成自然语言回复：{{code_query_output}}\\",\\"temperature\\":0.7}"},
    {"nodeId":"llm_ask_id","type":"llm","label":"要订单号","configJson":"{\\"systemPrompt\\":\\"请用户提供订单号\\",\\"temperature\\":0.7}"},
    {"nodeId":"end_success","type":"end","label":"查询成功"},
    {"nodeId":"end_ask","type":"end","label":"要求输入"}
  ],
  "edges": [
    {"edgeId":"e1","sourceNode":"start","targetNode":"llm_extract"},
    {"edgeId":"e2","sourceNode":"llm_extract","targetNode":"branch_check"},
    {"edgeId":"e3","sourceNode":"branch_check","targetNode":"code_query","condition":"true"},
    {"edgeId":"e4","sourceNode":"branch_check","targetNode":"llm_ask_id","condition":"false"},
    {"edgeId":"e5","sourceNode":"code_query","targetNode":"llm_reply"},
    {"edgeId":"e6","sourceNode":"llm_reply","targetNode":"end_success"},
    {"edgeId":"e7","sourceNode":"llm_ask_id","targetNode":"end_ask"}
  ]
}`

const router = useRouter()
const name = ref('')
const description = ref('')
const definition = ref(EXAMPLE_JSON)
const submitting = ref(false)

function format() {
  try {
    definition.value = JSON.stringify(JSON.parse(definition.value), null, 2)
  } catch {
    ElMessage.error('JSON 格式错误，无法格式化')
  }
}

async function handleSubmit() {
  if (!name.value.trim()) { ElMessage.error('请输入名称'); return }
  let parsed: any
  try { parsed = JSON.parse(definition.value) }
  catch { ElMessage.error('工作流配置 JSON 格式非法，请检查后重试'); return }

  const nodes = parsed.nodes || []
  const edges = parsed.edges || []
  if (!nodes.length) { ElMessage.error('工作流配置中至少需要一个节点'); return }
  if (!edges.length) { ElMessage.error('工作流配置中至少需要一条连线'); return }

  submitting.value = true
  try {
    await createWorkflow({ name: name.value.trim(), description: description.value.trim(), nodes, edges })
    notifySuccess('创建成功')
    router.push('/workflows')
  } catch { /* interceptor handles */ }
  finally { submitting.value = false }
}
</script>

<template>
  <div class="page-wrap">
    <div style="margin-bottom:16px">
      <el-button link size="small" @click="router.push('/workflows')">← 返回工作流列表</el-button>
      <h2 style="margin:4px 0 0">新建工作流</h2>
    </div>

    <el-card>
      <el-form label-position="top" style="max-width:900px">
        <el-form-item label="名称" required>
          <el-input v-model="name" placeholder="如：智能客服" maxlength="64" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="description" placeholder="可选，说明工作流的用途" maxlength="256" />
        </el-form-item>
        <el-form-item label="工作流配置" required>
          <el-input v-model="definition" type="textarea" :rows="20"
            style="font-family:var(--font-mono);font-size:13px" />
          <div style="margin-top:8px;display:flex;gap:8px">
            <el-button size="small" @click="format">格式化 JSON</el-button>
            <span style="font-size:12px;color:var(--text-tertiary);line-height:32px">
              填入 JSON，包含 nodes 和 edges 数组。可参考下方示例。
            </span>
          </div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" :disabled="!name.trim()" @click="handleSubmit">
            创建
          </el-button>
          <el-button @click="router.push('/workflows')">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.page-wrap { height: 100%; overflow-y: auto; padding: var(--space-lg); }
</style>
