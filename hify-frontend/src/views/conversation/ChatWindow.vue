<script setup lang="ts">
import { ref, watch, nextTick } from 'vue'
import { marked } from 'marked'
import {
  getMessageHistory, sendMessageStream, type MessageItem
} from '@/api/session'

marked.setOptions({ breaks: false, gfm: true })

interface DisplayMessage extends MessageItem { streaming?: boolean }

const props = defineProps<{ sessionId: number }>()

const messages = ref<DisplayMessage[]>([])
const inputText = ref('')
const sending = ref(false)
const listRef = ref<HTMLElement>()

async function loadHistory() {
  messages.value = []
  const list = await getMessageHistory(props.sessionId, 100)
  messages.value = list.reverse()
  await scrollToBottom()
}

async function handleSend() {
  const text = inputText.value.trim()
  if (!text || sending.value) return
  inputText.value = ''
  sending.value = true
  messages.value.push({ id: 0, sessionId: props.sessionId, role: 'user', content: text, messageIndex: 0, tokenCount: null, createdAt: new Date().toISOString() })
  const aiMsg: DisplayMessage = { id: 0, sessionId: props.sessionId, role: 'assistant', content: '', messageIndex: 0, tokenCount: null, createdAt: '', streaming: true }
  messages.value.push(aiMsg)
  await scrollToBottom()
  let local = ''; let raf = 0
  const s = sendMessageStream(props.sessionId, text, c => { local += c; if (!raf) raf = requestAnimationFrame(() => { aiMsg.content = local; raf = 0; scrollToBottom() }) })
  try { await s.promise } catch { aiMsg.content = '[请求失败]' }
  finally { cancelAnimationFrame(raf); aiMsg.content = local; aiMsg.streaming = false; sending.value = false; await scrollToBottom() }
}

async function scrollToBottom() {
  await nextTick()
  if (listRef.value) listRef.value.scrollTop = listRef.value.scrollHeight
}

function formatTime(ts: string) { if (!ts) return ''; return ts.replace('T', ' ').substring(0, 19) }
function md(c: string) { return marked.parse(c) as string }

watch(() => props.sessionId, loadHistory, { immediate: true })
</script>

<template>
  <div class="window">
    <div ref="listRef" class="msg-list">
      <div v-for="(m, i) in messages" :key="i" :class="['bubble', m.role]">
        <div v-if="m.role === 'user'" class="bubble-text">{{ m.content }}</div>
        <div v-else-if="m.streaming" class="bubble-text">{{ m.content }}</div>
        <div v-else class="bubble-text md-content" v-html="md(m.content || '')" />
        <div v-if="m.role === 'assistant' && !m.content && m.streaming" class="typing">
          <span class="dot" /><span class="dot" /><span class="dot" />
        </div>
        <div class="bubble-time">{{ formatTime(m.createdAt) }}</div>
      </div>
    </div>
    <div class="input-bar">
      <el-input v-model="inputText" type="textarea" :rows="2" :autosize="{ minRows: 2, maxRows: 6 }"
        placeholder="输入消息，Enter 发送，Shift+Enter 换行" :disabled="sending"
        @keydown.enter.exact.prevent="handleSend" />
      <el-button type="primary" :loading="sending" :disabled="!inputText.trim()" @click="handleSend">发送</el-button>
    </div>
  </div>
</template>

<style scoped>
.window { flex: 1; min-height: 0; display: flex; flex-direction: column; background: var(--bg-secondary); }
.msg-list { flex: 1; overflow-y: auto; padding: 20px 24px; display: flex; flex-direction: column; gap: 16px; }
.bubble { max-width: 70%; display: flex; flex-direction: column; gap: 4px; }
.bubble:first-child { margin-top: auto; }
.bubble.user { align-self: flex-end; }
.bubble.assistant { align-self: flex-start; }
.bubble-text { padding: 12px 16px; border-radius: 12px; font-size: 14px; line-height: 1.6; white-space: pre-wrap; word-break: break-word; }
.bubble.user .bubble-text { background: var(--gradient-primary); color: #fff; border-radius: 12px 12px 4px 12px; }
.bubble.assistant .bubble-text { background: var(--bg-surface); color: var(--text-primary); border: 1px solid var(--border-light); border-radius: 12px 12px 12px 4px; }
.bubble-time { font-size: 11px; color: var(--text-tertiary); padding: 0 4px; }
.bubble.user .bubble-time { text-align: right; }
.typing { display: flex; gap: 4px; padding: 16px; }
.dot { width: 6px; height: 6px; border-radius: 50%; background: var(--text-tertiary); animation: bounce 1.4s infinite ease-in-out both; }
.dot:nth-child(1) { animation-delay: -0.32s; } .dot:nth-child(2) { animation-delay: -0.16s; } .dot:nth-child(3) { animation-delay: 0s; }
@keyframes bounce { 0%,80%,100% { transform: scale(0); opacity: .3; } 40% { transform: scale(1); opacity: 1; } }
.input-bar { display: flex; gap: 10px; align-items: flex-end; padding: 12px 16px; background: var(--bg-surface); border-top: 1px solid var(--border-light); flex-shrink: 0; }
.send-btn { flex-shrink: 0; }
.md-content :deep(h1),.md-content :deep(h2),.md-content :deep(h3) { margin: 8px 0 4px; font-size:1em;font-weight:700; }
.md-content :deep(p) { margin: 4px 0; }
.md-content :deep(strong) { font-weight:700;color:var(--text-primary); }
.md-content :deep(code) { font-family:var(--font-mono);font-size:.9em;background:var(--bg-hover);padding:2px 5px;border-radius:4px; }
.md-content :deep(pre) { background:var(--color-bg-dark);color:#e0e0e0;padding:12px 16px;border-radius:var(--radius-md);overflow-x:auto;margin:8px 0;font-size:13px; }
.md-content :deep(pre code) { background:none;padding:0;color:inherit; }
.md-content :deep(ul),.md-content :deep(ol) { padding-left:20px;margin:4px 0; }
.md-content :deep(li) { margin:2px 0; }
.md-content :deep(blockquote) { border-left:3px solid var(--color-primary-400);padding-left:12px;margin:8px 0;color:var(--text-secondary); }
.md-content :deep(hr) { border:none;border-top:1px solid var(--border-light);margin:12px 0; }
</style>
