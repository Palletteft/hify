import { getPage, get, post, put, del, type PageData } from '@/utils/request'

export interface McpServerItem {
  id: number
  name: string
  description: string | null
  serverType: string
  command: string | null
  args: string | null
  url: string | null
  headersJson: string | null
  configJson: string | null
  status: number
  createdAt: string
}

export interface McpToolItem {
  id: number
  serverId: number
  name: string
  description: string | null
  inputSchema: string | null
}

export function getMcpList(page: number, size: number): Promise<PageData<McpServerItem>> {
  return getPage<McpServerItem>('/v1/mcp-servers', { page, pageSize: size } as Record<string, unknown>)
}

export function getMcpServer(id: number): Promise<McpServerItem> {
  return get<McpServerItem>(`/v1/mcp-servers/${id}`)
}

export function createMcp(data: Partial<McpServerItem>): Promise<McpServerItem> {
  return post<McpServerItem>('/v1/mcp-servers', data)
}

export function updateMcp(id: number, data: Partial<McpServerItem>): Promise<McpServerItem> {
  return put<McpServerItem>(`/v1/mcp-servers/${id}`, data)
}

export function deleteMcp(id: number): Promise<void> {
  return del<void>(`/v1/mcp-servers/${id}`)
}

export function testMcp(id: number): Promise<{ success: boolean; toolCount?: number; error?: string }> {
  return post(`/v1/mcp-servers/${id}/test`)
}

export function getMcpTools(serverId: number): Promise<McpToolItem[]> {
  return get<McpToolItem[]>(`/v1/mcp-servers/${serverId}/tools`)
}
