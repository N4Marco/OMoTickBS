import { message } from 'antd'

export const toast = {
  error: (msg: string) => message.error(msg),
  success: (msg: string) => message.success(msg),
  warning: (msg: string) => message.warning(msg),
  info: (msg: string) => message.info(msg)
}
