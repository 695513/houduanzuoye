import { ElMessageBox } from 'element-plus'

/**
 * 二次确认。
 *
 * ElMessageBox.confirm 在用户点「取消」或按 Esc 时会 reject，直接 await 而不接住的话，
 * 每次取消都会在控制台留下一条 Uncaught (in promise) cancel —— 业务上这只是"用户没确认"，
 * 不是错误。这里统一收敛成 true / false，调用方写成：
 *
 *   if (!(await confirmAction('确定删除吗？'))) return
 *
 * 注意只接住"用户取消"，接口本身抛出的异常仍由调用方处理。
 */
export async function confirmAction(message, title = '提示', options = {}) {
  try {
    await ElMessageBox.confirm(message, title, { type: 'warning', ...options })
    return true
  } catch {
    return false
  }
}

/**
 * 带输入框的确认，语义同上：用户取消返回 null，否则返回输入内容。
 */
export async function promptAction(message, title = '提示', options = {}) {
  try {
    const { value } = await ElMessageBox.prompt(message, title, options)
    return value
  } catch {
    return null
  }
}
