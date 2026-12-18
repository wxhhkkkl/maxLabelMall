import request from '@/config/axios'
import type { InvoiceApplyFields, TradeOrderInvoiceVO } from '@/api/mall/trade/invoice'

export interface OrderVO {
  // ========== 订单基本信息 ==========
  id?: number | null // 订单编号
  no?: string // 订单流水号
  createTime?: Date | null // 下单时间
  type?: number | null // 订单类型
  terminal?: number | null // 订单来源
  userId?: number | null // 用户编号
  agentUserId?: number | null // 代客下单的后台用户编号；null=客户自助
  agentUserName?: string | null // 代下单人昵称
  userIp?: string // 用户 IP
  userRemark?: string // 用户备注
  status?: number | null // 订单状态
  userDeleted?: boolean // 买家是否已在用户端删除（仅对 C 端隐藏，运营后台仍可见）
  productCount?: number | null // 购买的商品数量
  finishTime?: Date | null // 订单完成时间
  cancelTime?: Date | null // 订单取消时间
  cancelType?: number | null // 取消类型
  remark?: string // 商家备注

  // ========== 价格 + 支付基本信息 ==========
  payOrderId?: number | null // 支付订单编号
  payStatus?: boolean // 是否已支付
  payTime?: Date | null // 付款时间
  payChannelCode?: string // 支付渠道
  payChannelOrderNo?: string | null // 微信/支付宝等第三方交易单号
  totalPrice?: number | null // 商品原价（总）
  discountPrice?: number | null // 订单优惠（总）
  deliveryPrice?: number | null // 运费金额
  adjustPrice?: number | null // 订单调价（总）
  payPrice?: number | null // 应付金额（总）
  // ========== 收件 + 物流基本信息 ==========
  deliveryType?: number | null // 发货方式
  pickUpStoreId?: number // 自提门店编号
  pickUpVerifyCode?: string // 自提核销码
  deliveryTemplateId?: number | null // 配送模板编号
  logisticsId?: number | null // 发货物流公司编号
  logisticsNo?: string // 发货物流单号
  deliveryTime?: Date | null // 发货时间
  receiveTime?: Date | null // 收货时间
  receiverName?: string // 收件人名称
  receiverMobile?: string // 收件人手机
  receiverPostCode?: number | null // 收件人邮编
  receiverAreaId?: number | null // 收件人地区编号
  receiverAreaName?: string //收件人地区名字
  receiverDetailAddress?: string // 收件人详细地址

  // ========== 售后基本信息 ==========
  afterSaleStatus?: number | null // 售后状态
  refundPrice?: number | null // 退款金额

  // ========== 营销基本信息 ==========
  couponId?: number | null // 优惠劵编号
  couponPrice?: number | null // 优惠劵减免金额
  pointPrice?: number | null // 积分抵扣的金额
  vipPrice?: number | null // VIP 减免金额

  items?: OrderItemRespVO[] // 订单项列表
  // 下单用户信息
  user?: {
    id?: number | null
    nickname?: string
    avatar?: string
    mobile?: string | null
  }
  // 推广用户信息
  brokerageUser?: {
    id?: number | null
    nickname?: string
    avatar?: string
  }
  /**
   * 开票状态（订单列表的「是否需要发票」列）
   *
   * 取值同 `utils/invoice` 的 `INVOICE_STATUS`：0 待开票 / 10 已开票 / 20 已作废；
   * **未申请时后端不给值（null）** —— 列上显示「否」。
   */
  invoiceStatus?: number | null
  /**
   * 票种（订单列表「发票」列）：1 普票 / 2 增票 / 3 收据；未申请为 null
   *
   * 显示名用 `utils/invoice` 的 `invoiceTypeLabel` 取简称（列表格子窄，不用后端的全称）。
   */
  invoiceType?: number | null
  /** 开票申请详情（006）；未申请为 null */
  invoice?: TradeOrderInvoiceVO | null
  /** 是否企业授权订单（023）：代申请发票时须用企业抬头 */
  enterprise?: boolean
  /** 是否已在ERP系统开单（运营手工维护；2026-11-10） */
  erpCreated?: boolean
  /** ERP系统单号；未开单为 null */
  erpNo?: string | null
  // 订单操作日志
  logs?: OrderLogRespVO[]

  // ========== 008 对公转账 ==========
  /**
   * 是不是**待收款**的对公转账单（= 是对公单 且 未支付 且 财务还没确认）
   *
   * ⚠️ 别想用 `payChannelCode === 'offline'` 判 —— 对公单在**确认收款前**那一列是**空的**
   * （它记的是"支付成功的渠道"）。判定由服务端给。
   */
  offlineWaiting?: boolean
  /** 对公转账收款信息；**不是对公单时为 null** */
  offlinePayment?: OrderOfflinePaymentVO | null
  /** 是否定制订单（014）；普通订单为 null */
  customization?: boolean | null
  /** 定制要求；普通订单为 null */
  customizationDetail?: AdminCustomizationDetailVO | null
}

/** 管理后台 - 定制订单要求（014） */
export interface AdminCustomizationDetailVO {
  id: number
  materialId: number
  materialName: string
  width: number
  height: number
  quantity: number
  unitArea: number
  totalArea: number
  /** 业务模式：1 印刷（多色）/ 2 打印（黑色）/ 3 两者 / 4 空白标签 */
  mode: number
  form?: number
  sheetSpec?: string
  finishing?: number
  tearLine?: boolean
  rowCount?: number
  columnCount?: number
  rowGap?: number
  columnGap?: number
  axisDiameter?: string
  labelCount?: number
  templateName?: string
  dieCut: boolean
  urgent: boolean
  remark?: string | null
  breakdown: {
    print: number
    printing: number
    dieCut: number
    urgent: number
    subtotal: number
    total: number
  }
  files: Array<{ name: string; url: string; size?: number; type?: string }>
  paramSnapshot?: Record<string, unknown>
}

export interface OrderLogRespVO {
  content?: string
  createTime?: Date
  userType?: number
}

export interface OrderItemRespVO {
  // ========== 订单项基本信息 ==========
  id?: number | null // 编号
  userId?: number | null // 用户编号
  orderId?: number | null // 订单编号
  // ========== 商品基本信息 ==========
  spuId?: number | null // 商品 SPU 编号
  spuName?: string //商品 SPU 名称
  skuId?: number | null // 商品 SKU 编号
  picUrl?: string //商品图片
  count?: number | null //购买数量
  // ========== 价格 + 支付基本信息 ==========
  originalPrice?: number | null //商品原价（总）
  originalUnitPrice?: number | null //商品原价（单）
  discountPrice?: number | null //商品优惠（总）
  payPrice?: number | null //商品实付金额（总）
  orderPartPrice?: number | null //子订单分摊金额（总）
  orderDividePrice?: number | null //分摊后子订单实付金额（总）
  // ========== 营销基本信息 ==========
  // TODO 芋艿：在捉摸一下
  // ========== 售后基本信息 ==========
  afterSaleStatus?: number | null // 售后状态
  properties?: ProductPropertiesVO[] //属性数组
}

export interface ProductPropertiesVO {
  propertyId?: number | null // 属性的编号
  propertyName?: string // 属性的名称
  valueId?: number | null //属性值的编号
  valueName?: string // 属性值的名称
}

/** 交易订单统计 */
export interface TradeOrderSummaryRespVO {
  /** 订单数量 */
  orderCount?: number
  /** 订单金额 */
  orderPayPrice?: string
  /** 退款单数 */
  afterSaleCount?: number
  /** 退款金额 */
  afterSalePrice?: string
}

// 查询交易订单列表
export const getOrderPage = async (params: any) => {
  return await request.get<PageResult<OrderVO[]>>({ url: `/trade/order/page`, params })
}

/**
 * 导出交易订单 Excel（2026-11-10）
 *
 * ⚠️ 口径：**只按下单时间范围**导出，列表上的状态 / 支付方式等筛选条件不参与。
 */
export const exportOrderExcel = async (params: { createTime: [string, string] }) => {
  return await request.download({ url: `/trade/order/export-excel`, params })
}

// 查询交易订单统计
export const getOrderSummary = async (params: any) => {
  return await request.get<TradeOrderSummaryRespVO>({ url: `/trade/order/summary`, params })
}

// 查询交易订单详情
export const getOrder = async (id: number | null) => {
  return await request.get<OrderVO>({ url: `/trade/order/get-detail?id=` + id })
}

/** 物流轨迹（010）。`time` 线上是 epoch 毫秒数，`formatDate` 同时兼容字符串 */
export interface ExpressTrack {
  time?: Date | string | number
  content?: string
}

/** 该快递公司暂不支持查询（与后端 `ErrorCodeConstants.EXPRESS_QUERY_NOT_SUPPORTED` 对应） */
export const EXPRESS_QUERY_NOT_SUPPORTED = 1_011_004_103
/** 物流地图未配置发货地址 / 模板（010 追加） */
export const EXPRESS_MAP_NOT_CONFIGURED = 1_011_004_104
/** 物流地图无法生成（历史单缺 region / 无运单号） */
export const EXPRESS_MAP_NOT_AVAILABLE = 1_011_004_105

// 查询交易订单物流详情
export const getExpressTrackList = async (id: number | null) => {
  return await request.get<ExpressTrack[]>({
    url: `/trade/order/get-express-track-list?id=` + id,
    // silent：不弹全局错误通知，并把业务 code 一起 reject，详情页才能内联区分「暂不支持」（FR-261）
    silent: true
  })
}

// 查询交易订单物流地图地址（010 追加）
export const getExpressMapUrl = async (id: number | null) => {
  return await request.get<string>({
    url: `/trade/order/get-express-map-url?id=` + id,
    silent: true
  })
}

export interface DeliveryVO {
  id?: number // 订单编号
  logisticsId: number | null // 物流公司编号
  logisticsNo: string // 物流编号
  /** 发货地址地区编号（010 追加；省市区） */
  deliveryFromAreaId?: number | null
  /** 发货地址详情（010 追加） */
  deliveryFromAddress?: string
}

export interface DeliveryDefaultAddress {
  areaId: number | null
  address: string
}

// 订单发货
export const deliveryOrder = async (data: DeliveryVO) => {
  return await request.put({ url: `/trade/order/delivery`, data })
}

// 获得发货默认地址（010 追加）
export const getDeliveryDefaultAddress = async () => {
  return await request.get<DeliveryDefaultAddress>({
    url: '/trade/order/get-delivery-default-address'
  })
}

// 订单备注
export const updateOrderRemark = async (data: any) => {
  return await request.put({ url: `/trade/order/update-remark`, data })
}

// 订单调价
export const updateOrderPrice = async (data: any) => {
  return await request.put({ url: `/trade/order/update-price`, data })
}

/**
 * 更新订单 ERP 开单状态（2026-11-10）
 *
 * 标记已开单时 `erpNo` 必填；撤销时传 `erpCreated: false`，服务端会清空单号。
 */
export const updateOrderErp = async (data: { id: number; erpCreated: boolean; erpNo?: string }) => {
  return await request.put({ url: `/trade/order/update-erp`, data })
}

// 修改订单地址
export const updateOrderAddress = async (data: any) => {
  return await request.put({ url: `/trade/order/update-address`, data })
}

// 订单核销
export const pickUpOrder = async (id: number) => {
  return await request.put({ url: `/trade/order/pick-up-by-id?id=${id}` })
}

// 订单核销
export const pickUpOrderByVerifyCode = async (pickUpVerifyCode: string) => {
  return await request.put({
    url: `/trade/order/pick-up-by-verify-code`,
    params: { pickUpVerifyCode }
  })
}

// 查询核销码对应的订单
export const getOrderByPickUpVerifyCode = async (pickUpVerifyCode: string) => {
  return await request.get<OrderVO>({
    url: `/trade/order/get-by-pick-up-verify-code`,
    params: { pickUpVerifyCode }
  })
}

// ==================== 008 对公转账 ====================

/** 对公转账收款信息（确认收款后才有内容） */
export interface OrderOfflinePaymentVO {
  bankSerialNo?: string // 银行流水号
  payerName?: string // 打款方名称
  paidTime?: Date | null // 到账时间
  remark?: string // 备注
  confirmUserId?: number // 确认人（后台用户编号）
  confirmTime?: Date | null // 确认时间；为空表示还没确认
}

/** 确认对公转账收款 */
export interface OfflineConfirmVO {
  id?: number // 订单编号
  bankSerialNo: string // 银行流水号（**必填**，FR-204）
  payerName?: string // 打款方名称（选填）
  paidTime?: Date | null // 到账时间（选填）
  remark?: string // 备注（选填）
}

/**
 * 确认**对公转账收款**（008 / FR-203）
 *
 * ⚠️ 权限点是 **`trade:order:confirm-paid`**（独立），与「取消订单」不共用。
 * 它是**资金动作**：确认即生效、无二级复核（Q42），所以流水号必填、确认人由服务端记录。
 */
export const confirmOfflinePaid = async (data: OfflineConfirmVO) => {
  return await request.put({ url: `/trade/order/confirm-offline-paid`, data })
}

/**
 * 后台**取消订单**（008 / FR-213）
 *
 * ⚠️ 只能取消**未支付**订单：已支付的要走**退款**（取消不改金额，账对不上）。
 * 对公转账单**不参与超时自动取消**（FR-212），弃单只能靠这个入口清。
 */
export const cancelOrder = async (data: { id: number; reason?: string }) => {
  return await request.put({ url: `/trade/order/cancel`, data })
}

// ==================== 017 代客下单 ====================

export interface AgentOrderItem {
  skuId: number
  count: number
}

export interface AgentSettlementReq {
  /** 加密狗编号（加密狗授权订单必填） */
  maxlabelDongleId?: number
  userId: number
  items: AgentOrderItem[]
  addressId?: number
}

export interface AgentSettlementResp {
  deliveryType: number
  items: Array<{
    skuId: number
    spuId?: number
    spuName?: string
    picUrl?: string
    price?: number
    count?: number
    properties?: Array<{ propertyName: string; valueName: string }>
  }>
  price: {
    totalPrice: number
    discountPrice: number
    deliveryPrice: number
    couponPrice: number
    pointPrice: number
    vipPrice: number
    payPrice: number
  }
  address?: {
    id: number
    name: string
    mobile: string
    areaId?: number
    areaName?: string
    detailAddress?: string
  } | null
  coupons?: unknown[]
  usePoint?: number
  totalPoint?: number
  promotions?: unknown[]
  enterprise?: boolean
  offlinePayEnabled?: boolean
  offlinePayTip?: string
}

export interface AgentCreateReq extends AgentSettlementReq {
  userRemark?: string
  /** 不传 = 在线支付；offline = 对公转账 */
  payChannelCode?: string | null
  /** 051：是否生成微信支付链接（仅在线支付、应付 > 0） */
  payLink?: boolean
  /** 开票申请（023）：不传 = 不开票 */
  invoice?: InvoiceApplyFields
}

export interface AgentCreateResp {
  orderId: number
  payOrderId?: number | null
  payPrice: number
  orderStatus: number
  /** 051：微信支付链接（仅 payLink=true 时返回） */
  agentPayLink?: string | null
}

export interface AgentPayReq {
  orderId: number
  /** wx_native / alipay_pc */
  channelCode: string
}

export interface AgentPayResp {
  status: number
  displayMode: string
  displayContent: string
}

export interface AgentPayStatusResp {
  orderId: number
  orderStatus: number
  payStatus: boolean
  payOrderId?: number | null
}

/** 代客下单：结算预览（服务端按目标客户算价） */
export const agentSettlement = async (data: AgentSettlementReq) => {
  return await request.post<AgentSettlementResp>({ url: '/trade/order/agent-settlement', data })
}

/** 代客下单：创建订单 */
export const agentCreate = async (data: AgentCreateReq) => {
  return await request.post<AgentCreateResp>({ url: '/trade/order/agent-create', data })
}

/** 代客下单：发起在线支付（服务端白名单 wx_native / alipay_pc） */
export const agentPay = async (data: AgentPayReq) => {
  return await request.post<AgentPayResp>({ url: '/trade/order/agent-pay', data })
}

/** 代客下单：查询支付状态（页面轮询） */
export const getAgentPayStatus = async (orderId: number) => {
  return await request.get<AgentPayStatusResp>({
    url: '/trade/order/agent-pay-status',
    params: { orderId }
  })
}
