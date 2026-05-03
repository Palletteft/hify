<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import SessionSidebar from './SessionSidebar.vue'
import ChatWindow from './ChatWindow.vue'

const route = useRoute()
const router = useRouter()

const activeId = ref<number | null>(
  route.query.sessionId ? Number(route.query.sessionId) : null
)

function handleSelect(id: number) {
  activeId.value = id
  router.replace({ query: { sessionId: id } })
}

watch(activeId, (id) => {
  if (!id) router.replace({ query: {} })
})
</script>

<template>
  <div class="chat-layout">
    <div class="sidebar-wrap">
      <SessionSidebar :active-id="activeId" @select="handleSelect" />
    </div>
    <div class="main-wrap">
      <ChatWindow v-if="activeId" :key="activeId" :session-id="activeId" />
      <div v-else class="placeholder">
        <el-empty description="选择一个会话或创建新对话" :image-size="80" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.chat-layout { position: absolute; top: 0; left: 0; right: 0; bottom: 0; display: flex; }
.sidebar-wrap { width: 280px; flex-shrink: 0; }
.main-wrap { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.placeholder { flex: 1; display: flex; align-items: center; justify-content: center; }
</style>
