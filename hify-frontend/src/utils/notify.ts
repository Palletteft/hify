import { ElMessage } from 'element-plus'

const DEFAULTS = { duration: 2000, showClose: true }

export function notifySuccess(msg: string) {
  ElMessage.success({ message: msg, ...DEFAULTS })
}

export function notifyError(msg: string) {
  ElMessage.error({ message: msg, duration: 4000, showClose: true })
}

export function notifyWarning(msg: string) {
  ElMessage.warning({ message: msg, ...DEFAULTS })
}
