import { ref, type Ref } from 'vue'

interface UseRequestReturn<T, Args extends unknown[]> {
  data: Ref<T | null>
  loading: Ref<boolean>
  error: Ref<string | null>
  execute: (...args: Args) => Promise<T | null>
}

export function useRequest<T, Args extends unknown[] = []>(
  apiFn: (...args: Args) => Promise<T>,
): UseRequestReturn<T, Args> {
  const data = ref<T | null>(null) as Ref<T | null>
  const loading = ref(false)
  const error = ref<string | null>(null)

  async function execute(...args: Args): Promise<T | null> {
    loading.value = true
    error.value = null
    try {
      const result = await apiFn(...args)
      data.value = result
      return result
    } catch (e) {
      const msg = e instanceof Error ? e.message : '请求失败'
      error.value = msg
      return null
    } finally {
      loading.value = false
    }
  }

  return { data, loading, error, execute }
}
