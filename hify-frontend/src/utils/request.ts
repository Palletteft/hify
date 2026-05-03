import axios from 'axios'
import { ElMessage } from 'element-plus'

const instance = axios.create({
  baseURL: '/api',
  timeout: 30000,
})

instance.interceptors.response.use(
  (res) => {
    const { code, message, data } = res.data
    if (code === 200) {
      return data
    }
    ElMessage.error(message || '请求失败')
    return Promise.reject(new Error(message))
  },
  (error) => {
    ElMessage.error(error.message || '网络错误')
    return Promise.reject(error)
  },
)

export async function get<T>(url: string, params?: Record<string, unknown>): Promise<T> {
  return instance.get(url, { params }) as Promise<T>
}

export async function post<T>(url: string, data?: unknown): Promise<T> {
  return instance.post(url, data) as Promise<T>
}

export async function put<T>(url: string, data?: unknown): Promise<T> {
  return instance.put(url, data) as Promise<T>
}

export async function del<T>(url: string): Promise<T> {
  return instance.delete(url) as Promise<T>
}

/** 分页请求 — 保留 total/page/size 元数据 */
export interface PageData<T> {
  records: T[]
  total: number
  page: number
  size: number
}

const rawInstance = axios.create({ baseURL: '/api', timeout: 30000 })

export async function getPage<T>(url: string, params?: Record<string, unknown>): Promise<PageData<T>> {
  const res = await rawInstance.get<PageData<T>>(url, { params })
  if (res.data.code !== 200) {
    ElMessage.error(res.data.message || '请求失败')
    return Promise.reject(new Error(res.data.message))
  }
  return {
    records: res.data.data,
    total: res.data.total,
    page: res.data.page,
    size: res.data.size,
  }
}

