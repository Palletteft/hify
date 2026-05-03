import { getPage, get, post, put, del, type PageData } from '@/utils/request'

export interface KnowledgeBaseItem {
  id: number
  name: string
  description: string | null
  embeddingModel: string
  chunkSize: number
  chunkOverlap: number
  status: string
  createdAt: string
}

export interface KnowledgeDocumentItem {
  id: number
  knowledgeBaseId: number
  fileName: string
  fileType: string
  fileSize: number
  chunkCount: number
  status: string
  errorMsg: string | null
  createdAt: string
}

// KB CRUD
export function getKbList(page: number, size: number): Promise<PageData<KnowledgeBaseItem>> {
  return getPage<KnowledgeBaseItem>('/v1/knowledge-bases', { page, pageSize: size } as Record<string, unknown>)
}

export function createKb(data: { name: string; description?: string }): Promise<KnowledgeBaseItem> {
  return post<KnowledgeBaseItem>('/v1/knowledge-bases', data)
}

export function updateKb(id: number, data: { name?: string; description?: string; status?: string }): Promise<KnowledgeBaseItem> {
  return put<KnowledgeBaseItem>(`/v1/knowledge-bases/${id}`, data)
}

export function deleteKb(id: number): Promise<void> {
  return del<void>(`/v1/knowledge-bases/${id}`)
}

// Documents
export function getDocList(kbId: number, page: number, size: number): Promise<PageData<KnowledgeDocumentItem>> {
  return getPage<KnowledgeDocumentItem>(`/v1/knowledge-bases/${kbId}/documents`, { page, pageSize: size } as Record<string, unknown>)
}

export function deleteDoc(kbId: number, docId: number): Promise<void> {
  return del<void>(`/v1/knowledge-bases/${kbId}/documents/${docId}`)
}
