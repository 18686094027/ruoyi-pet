-- ============================================================
-- 第2批: 直播/会员日志/充值订单/订单明细/积分/促销/提醒 (已对齐实际列)
-- ============================================================

ALTER TABLE live_pet
  COMMENT='直播宠物表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE live_sale_order
  COMMENT='直播销售订单表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE member_balance_log
  COMMENT='会员余额变动日志',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN member_id bigint(20) NOT NULL COMMENT '会员ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间';

ALTER TABLE member_card_use_log
  COMMENT='会员卡使用日志',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN card_id bigint(20) NOT NULL COMMENT '会员卡ID',
  MODIFY COLUMN member_id bigint(20) NOT NULL COMMENT '会员ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间';

ALTER TABLE member_coupon
  COMMENT='会员优惠券表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN member_id bigint(20) NOT NULL COMMENT '会员ID',
  MODIFY COLUMN coupon_id bigint(20) NOT NULL COMMENT '优惠券ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE member_recharge_order
  COMMENT='会员充值订单表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '充值ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN member_id bigint(20) DEFAULT NULL COMMENT '会员ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE `order`
  COMMENT='订单表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN member_id bigint(20) DEFAULT NULL COMMENT '会员ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE order_item
  COMMENT='订单商品明细表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE order_refund
  COMMENT='订单退款表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '退款ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN refund_no varchar(255) DEFAULT NULL COMMENT '退款单号',
  MODIFY COLUMN order_id bigint(20) DEFAULT NULL COMMENT '原订单ID',
  MODIFY COLUMN order_no varchar(255) DEFAULT NULL COMMENT '原订单号',
  MODIFY COLUMN member_id bigint(20) DEFAULT NULL COMMENT '会员ID',
  MODIFY COLUMN refund_amount decimal(12,2) DEFAULT NULL COMMENT '退款金额',
  MODIFY COLUMN refund_time datetime DEFAULT NULL COMMENT '退款时间',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE points_exchange
  COMMENT='积分兑换表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '兑换ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE points_rule
  COMMENT='积分规则表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '规则ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE promotion_activity
  COMMENT='促销活动表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '活动ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE reminder_message
  COMMENT='提醒消息表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE reminder_setting
  COMMENT='提醒设置表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '设置ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';
