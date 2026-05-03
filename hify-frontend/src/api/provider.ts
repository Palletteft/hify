import { getPage, get, post, put, del, type PageData } from '@/utils/request'

export interface ProviderItem {
  id: number
  name: string
  type: string
  authConfig: string
  status: string
  displayOrder: number
  lastHealthAt: string | null
  lastHealthMs: number | null
  lastHealthErr: string | null
  createdAt: string
  updatedAt: string
}

export interface ProviderCreateReq {
  name: string
  type: string
  apiKey: string
  baseUrl: string
}

export interface ConnectivityTestResult {
  success: boolean
  latencyMs: number
  modelCount: number
  syncedCount: number
  syncedModelIds: string[]
  errorMessage: string | null
}

export function getProviderList(page: number, size: number): Promise<PageData<ProviderItem>> {
  return getPage<ProviderItem>('/v1/providers', { page, pageSize: size } as Record<string, unknown>)
}

export function createProvider(data: ProviderCreateReq): Promise<ProviderItem> {
  return post<ProviderItem>('/v1/providers', data)
}

export function updateProvider(id: number, data: ProviderCreateReq): Promise<ProviderItem> {
  return put<ProviderItem>(`/v1/providers/${id}`, data)
}

export function deleteProvider(id: number): Promise<void> {
  return del<void>(`/v1/providers/${id}`)
}

export function testConnection(id: number): Promise<ConnectivityTestResult> {
  return post<ConnectivityTestResult>(`/v1/providers/${id}/test`)
}
