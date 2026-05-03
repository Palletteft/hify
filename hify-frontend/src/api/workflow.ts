import { getPage, get, post, del, type PageData } from '@/utils/request'

export interface WorkflowItem {
  id: number
  name: string
  description: string | null
  status: string
  createdAt: string
}

export interface WorkflowNodeDto {
  nodeId: string
  type: string
  label: string
  positionX?: number
  positionY?: number
  configJson?: string
}

export interface WorkflowEdgeDto {
  edgeId: string
  sourceNode: string
  targetNode: string
  condition?: string
  label?: string
}

export interface WorkflowCreateReq {
  name: string
  description?: string
  nodes: WorkflowNodeDto[]
  edges: WorkflowEdgeDto[]
}

export function getWorkflowList(page: number, size: number): Promise<PageData<WorkflowItem>> {
  return getPage<WorkflowItem>('/v1/workflows', { page, pageSize: size } as Record<string, unknown>)
}

export function getWorkflow(id: number): Promise<any> {
  return get<any>(`/v1/workflows/${id}`)
}

export function createWorkflow(data: WorkflowCreateReq): Promise<WorkflowItem> {
  return post<WorkflowItem>('/v1/workflows', data)
}

export function publishWorkflow(id: number): Promise<void> {
  return post<void>(`/v1/workflows/${id}/publish`)
}

export function deleteWorkflow(id: number): Promise<void> {
  return del<void>(`/v1/workflows/${id}`)
}
