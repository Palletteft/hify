import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/model' },
    { path: '/model', component: () => import('@/views/provider/ProviderList.vue') },
    { path: '/agent', component: () => import('@/views/agent/AgentList.vue') },
    { path: '/knowledge-bases', component: () => import('@/views/knowledge/KnowledgeList.vue') },
    { path: '/knowledge-bases/:id/documents', component: () => import('@/views/knowledge/DocumentList.vue') },
    { path: '/workflows', component: () => import('@/views/workflow/WorkflowList.vue') },
    { path: '/workflows/create', component: () => import('@/views/workflow/WorkflowCreate.vue') },
    { path: '/mcp-servers', component: () => import('@/views/mcp/McpServerList.vue') },
    { path: '/conversation', component: () => import('@/views/conversation/ChatView.vue') },
  ],
})

export default router
