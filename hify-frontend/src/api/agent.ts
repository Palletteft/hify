import { getPage, get, post, put, del, type PageData } from '@/utils/request'

export interface AgentItem {
  id: number
  name: string
  description: string | null
  systemPrompt: string | null
  modelId: number
  modelName: string
  providerName: string
  providerType: string
  knowledgeId: number | null
  knowledgeBaseName: string | null
  paramsJson: string | null
  status: string
  toolCount: number
  createdAt: string
  updatedAt: string
}

export interface AgentCreateReq {
  name: string
  description?: string
  systemPrompt?: string
  modelId: number
  knowledgeId?: number
  paramsJson?: string
}

export function getAgentList(page: number, size: number): Promise<PageData<AgentItem>> {
  return getPage<AgentItem>('/v1/agents', { page, pageSize: size } as Record<string, unknown>)
}

export function getAgent(id: number): Promise<AgentItem> {
  return get<AgentItem>(`/v1/agents/${id}`)
}

export function createAgent(data: AgentCreateReq): Promise<AgentItem> {
  return post<AgentItem>('/v1/agents', data)
}

export function updateAgent(id: number, data: AgentCreateReq & { status?: string }): Promise<AgentItem> {
  return put<AgentItem>(`/v1/agents/${id}`, data)
}

export function deleteAgent(id: number): Promise<void> {
  return del<void>(`/v1/agents/${id}`)
}
