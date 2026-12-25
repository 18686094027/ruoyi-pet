export interface BizStatusOption {
  label: string;
  value: number;
  tag: 'success' | 'warning' | 'info' | 'danger';
}

/** 统一支付状态：与后端 OrderRefundController 口径一致 */
export const BIZ_PAY_STATUS: BizStatusOption[] = [
  { label: '未支付', value: 0, tag: 'warning' },
  { label: '已支付', value: 1, tag: 'success' },
  { label: '已退款', value: 2, tag: 'info' },
  { label: '部分退款', value: 3, tag: 'warning' }
]

export const payStatusLabel = (v: any) => BIZ_PAY_STATUS.find(o => o.value === v)?.label ?? '-'
export const payStatusTag = (v: any) => BIZ_PAY_STATUS.find(o => o.value === v)?.tag ?? ''
