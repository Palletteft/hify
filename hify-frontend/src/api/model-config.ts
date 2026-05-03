import { get } from '@/utils/request'

export interface ModelConfigItem {
  id: number
  providerId: number
  modelId: string
  displayName: string
  contextWindow: number
  maxOutputTokens: number
  enabled: number
  isDefault: number
  paramsJson: string
}

export function getModelConfigs(providerId: number): Promise<ModelConfigItem[]> {
  return get<ModelConfigItem[]>('/v1/model-configs', { providerId } as Record<string, unknown>)
}
