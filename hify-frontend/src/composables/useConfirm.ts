import { ElMessageBox } from 'element-plus'
import { notifySuccess } from '@/utils/notify'

type ConfirmHandler = () => Promise<unknown>

export function useConfirm(message = '确定要删除吗？') {
  async function confirmDelete(apiFn: ConfirmHandler, successMsg = '删除成功'): Promise<boolean> {
    try {
      await ElMessageBox.confirm(message, '确认操作', {
        type: 'warning',
        confirmButtonText: '确定',
        cancelButtonText: '取消',
      })
      await apiFn()
      notifySuccess(successMsg)
      return true
    } catch {
      return false
    }
  }

  return { confirmDelete }
}
