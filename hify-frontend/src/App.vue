<script setup lang="ts">
import { computed, ref, shallowRef } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Setting, User, ChatDotRound, Document, Share, Connection } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const collapsed = ref(false)
const version = 'v1.0.0'

const menuItems = [
  { path: '/model',         label: '模型管理', icon: shallowRef(Setting) },
  { path: '/agent',            label: 'Agent 管理', icon: shallowRef(User) },
  { path: '/knowledge-bases',  label: '知识库',    icon: shallowRef(Document) },
  { path: '/workflows',        label: '工作流',    icon: shallowRef(Share) },
  { path: '/mcp-servers',      label: 'MCP 工具',  icon: shallowRef(Connection) },
  { path: '/conversation',     label: '对话',       icon: shallowRef(ChatDotRound) },
]

const currentLabel = computed(() => {
  const item = menuItems.find(m => m.path === route.path)
  return item?.label ?? ''
})

function isActive(path: string) { return route.path === path }
function navigate(path: string)  { router.push(path) }
</script>

<template>
  <el-container class="layout">
    <!-- ================================ 侧边栏 ================================ -->
    <aside :class="['sidebar', { collapsed }]">
      <div class="logo-area">
        <div class="logo-svg">
          <svg viewBox="0 0 24 24" fill="none">
            <polygon points="12,2 21,7.5 21,16.5 12,22 3,16.5 3,7.5"
                     stroke="url(#logoGrad)" stroke-width="1.2"
                     fill="rgba(108,92,231,0.08)" />
            <line x1="12" y1="22" x2="12" y2="15.5" stroke="url(#logoGrad)" stroke-width="1.2"/>
            <line x1="3"  y1="7.5" x2="12" y2="15.5" stroke="url(#logoGrad)" stroke-width="1.2"/>
            <line x1="21" y1="7.5" x2="12" y2="15.5" stroke="url(#logoGrad)" stroke-width="1.2"/>
            <defs>
              <linearGradient id="logoGrad" x1="2" y1="2" x2="22" y2="22">
                <stop offset="0%" stop-color="#a78bfa"/>
                <stop offset="100%" stop-color="#6c5ce7"/>
              </linearGradient>
            </defs>
          </svg>
        </div>
        <transition name="fade">
          <div v-show="!collapsed" class="logo-text">
            <p class="logo-brand">Hify</p>
            <p class="logo-sub">AI Agent Platform</p>
          </div>
        </transition>
      </div>

      <nav class="menu-nav">
        <div
          v-for="item in menuItems"
          :key="item.path"
          :class="['menu-item', { active: isActive(item.path) }]"
          @click="navigate(item.path)"
        >
          <component :is="item.icon" class="menu-icon" />
          <span v-show="!collapsed" class="menu-label">{{ item.label }}</span>
          <span v-if="isActive(item.path) && !collapsed" class="active-dot" />
        </div>
      </nav>

      <div class="sidebar-footer">
        <div class="collapse-btn" @click="collapsed = !collapsed">
          <span class="collapse-icon">{{ collapsed ? '▷' : '◁' }}</span>
        </div>
        <transition name="fade">
          <span v-show="!collapsed" class="version">{{ version }}</span>
        </transition>
      </div>
    </aside>

    <!-- ================================ 内容区 ================================ -->
    <div class="main-wrapper">
      <!-- 顶栏 -->
      <header class="top-bar">
        <el-breadcrumb separator="/">
          <el-breadcrumb-item :to="{ path: '/' }">Home</el-breadcrumb-item>
          <el-breadcrumb-item v-if="currentLabel">{{ currentLabel }}</el-breadcrumb-item>
        </el-breadcrumb>

        <div class="user-area">
          <el-avatar :size="32" icon="UserFilled" />
          <span class="user-name">Admin</span>
        </div>
      </header>

      <!-- 页面内容 -->
      <div class="content-area">
        <router-view />
      </div>
    </div>
  </el-container>
</template>

<style scoped>
/* ============================================================
   布局
   ============================================================ */
.layout {
  min-height: 100vh;
}
.main-wrapper {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
}

/* ============================================================
   侧边栏
   ============================================================ */
.sidebar {
  width: var(--sidebar-width);
  background: var(--color-bg-dark);
  display: flex;
  flex-direction: column;
  border-right: 1px solid var(--color-border-dark);
  transition: width var(--transition-base);
  overflow: hidden;
  flex-shrink: 0;
}
.sidebar.collapsed { width: 64px; }

.logo-area {
  display: flex; align-items: center; gap: 12px;
  padding: 20px 16px;
  border-bottom: 1px solid var(--color-border-dark);
  min-height: 76px;
}
.logo-svg svg { width: 32px; height: 32px; display: block; flex-shrink: 0; }
.logo-text { white-space: nowrap; overflow: hidden; }
.logo-brand {
  font-size: 18px; font-weight: 800; letter-spacing: 0.02em;
  background: linear-gradient(135deg, #a78bfa, #6c5ce7);
  -webkit-background-clip: text; -webkit-text-fill-color: transparent;
  background-clip: text; line-height: 1.2;
}
.logo-sub {
  font-size: 11px; color: rgba(255,255,255,0.35);
  letter-spacing: 0.06em; text-transform: uppercase; font-weight: 500; line-height: 1.4;
}

.menu-nav { flex: 1; padding: 12px 8px; display: flex; flex-direction: column; gap: 2px; }
.menu-item {
  display: flex; align-items: center; gap: 10px; height: 42px; padding: 0 12px;
  border-radius: var(--radius-md); color: var(--color-text-dark);
  cursor: pointer; position: relative; transition: all var(--transition-fast);
  user-select: none; white-space: nowrap;
}
.menu-item:hover { color: var(--color-text-dark-hover); background: var(--color-bg-dark-hover); }
.menu-item.active { color: #fff; background: var(--color-bg-dark-active); }
.menu-item.active::before {
  content: ''; position: absolute; left: 0; top: 8px; bottom: 8px;
  width: 3px; border-radius: 0 3px 3px 0; background: var(--color-primary-500);
}
.menu-icon { width: 20px; height: 20px; flex-shrink: 0; opacity: 0.7; transition: opacity var(--transition-fast); }
.menu-item:hover .menu-icon, .menu-item.active .menu-icon { opacity: 1; }
.menu-label { font-size: 14px; font-weight: 500; }
.active-dot {
  margin-left: auto; width: 6px; height: 6px; border-radius: 50%;
  background: var(--color-accent-500); box-shadow: 0 0 6px rgba(0,184,122,0.5);
}

.sidebar-footer {
  display: flex; align-items: center; justify-content: space-between;
  padding: 12px 16px; border-top: 1px solid var(--color-border-dark);
  min-height: 52px; gap: 8px;
}
.collapse-btn {
  width: 32px; height: 32px; display: flex; align-items: center; justify-content: center;
  border-radius: var(--radius-sm); color: rgba(255,255,255,0.5);
  cursor: pointer; transition: all var(--transition-fast); flex-shrink: 0;
}
.collapse-btn:hover { color: #fff; background: var(--color-bg-dark-hover); }
.collapse-icon { font-size: 12px; }
.version {
  font-size: 12px; color: rgba(255,255,255,0.3);
  font-family: var(--font-mono); white-space: nowrap;
}

/* ============================================================
   顶栏
   ============================================================ */
.top-bar {
  display: flex; align-items: center; justify-content: space-between;
  height: var(--header-height); padding: 0 var(--space-lg);
  background: var(--bg-surface);
  border-bottom: 1px solid var(--border-light);
  flex-shrink: 0;
}
.user-area {
  display: flex; align-items: center; gap: var(--space-sm);
  color: var(--text-primary); font-size: 14px; font-weight: 500;
}

/* ============================================================
   内容区
   ============================================================ */
.content-area {
  flex: 1; padding: 0;
  background: var(--bg-secondary);
  overflow: hidden;
  min-height: 0;
  position: relative;
}

/* 过渡 */
.fade-enter-active, .fade-leave-active { transition: opacity var(--transition-base); }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>
