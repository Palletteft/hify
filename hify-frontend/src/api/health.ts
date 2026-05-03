import { get } from '@/utils/request'

export function getHealth(): Promise<string> {
  return get<string>('/v1/health')
}
