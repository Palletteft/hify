import { getPage, get, post, put, del, type PageData } from '@/utils/request'

export interface SessionItem {
  id: number
  title: string
  agentId: number
  agentName: string | null
  modelName: string | null
  status: string
  lastMessageAt: string | null
  messageCount: number
  createdAt: string
}

export interface MessageItem {
  id: number
  sessionId: number
  role: 'user' | 'assistant'
  content: string
  messageIndex: number
  tokenCount: number | null
  createdAt: string
}

export function getSessionList(page: number, size: number): Promise<PageData<SessionItem>> {
  return getPage<SessionItem>('/v1/sessions', { page, pageSize: size } as Record<string, unknown>)
}

export function getSession(id: number): Promise<SessionItem> {
  return get<SessionItem>(`/v1/sessions/${id}`)
}

export function createSession(agentId: number, title?: string, knowledgeId?: number, workflowId?: number): Promise<SessionItem> {
  return post<SessionItem>('/v1/sessions', { agentId, title: title || '新对话', knowledgeId: knowledgeId || null, workflowId: workflowId || null })
}

export function closeSession(id: number): Promise<void> {
  return put<void>(`/v1/sessions/${id}/close`)
}

export function deleteSession(id: number): Promise<void> {
  return del<void>(`/v1/sessions/${id}`)
}

export function getMessageHistory(sessionId: number, limit = 50): Promise<MessageItem[]> {
  return get<MessageItem[]>(`/v1/sessions/${sessionId}/messages`, { limit } as Record<string, unknown>)
}

export interface SSEStream {
  abort: () => void
  promise: Promise<{ content: string }>
}

export function sendMessageStream(sessionId: number, content: string, onChunk: (text: string) => void): SSEStream {
  const controller = new AbortController()
  const promise = fetch(`/api/v1/sessions/${sessionId}/messages`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ content }),
    signal: controller.signal,
  }).then(async (res) => {
    if (!res.ok) throw new Error('HTTP ' + res.status)
    const reader = res.body!.getReader()
    const decoder = new TextDecoder()
    let buf = ''
    let full = ''
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buf += decoder.decode(value, { stream: true })
      // process complete lines, keep partial line for next iteration
      let nl = buf.lastIndexOf('\n')
      if (nl === -1) continue
      const complete = buf.substring(0, nl)
      buf = buf.substring(nl + 1)
      for (const line of complete.split('\n')) {
        if (line.startsWith('data:')) {
          const t = line.substring(5).replace(/\\n/g, '\n').replace(/\\\\/g, '\\')
          if (t && t !== '[DONE]') {
            full += t; onChunk(t)
          }
        }
      }
    }
    // flush leftover
    if (buf.startsWith('data:')) {
      const t = buf.substring(5).replace(/\\n/g, '\n').replace(/\\\\/g, '\\')
      if (t && t !== '[DONE]') { full += t; onChunk(t) }
    }
    return { content: full }
  })
  return { promise, abort: () => controller.abort() }
}
