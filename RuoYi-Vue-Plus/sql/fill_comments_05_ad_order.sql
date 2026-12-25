-- ============================================================
-- 第1批: 广告/售后/收银/佣金/优惠券 (已对齐实际列)
-- ============================================================

ALTER TABLE ad
  COMMENT='广告表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '广告ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE ad_placement
  COMMENT='广告位表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '广告位ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE ad_position
  COMMENT='广告位置表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '位置ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE after_sale
  COMMENT='售后表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '售后ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN member_id bigint(20) DEFAULT NULL COMMENT '会员ID',
  MODIFY COLUMN order_id bigint(20) DEFAULT NULL COMMENT '关联订单ID',
  MODIFY COLUMN order_no varchar(255) DEFAULT NULL COMMENT '关联订单号',
  MODIFY COLUMN refund_amount decimal(12,2) DEFAULT NULL COMMENT '退款金额',
  MODIFY COLUMN refund_time datetime DEFAULT NULL COMMENT '退款时间',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE boarding_order
  COMMENT='寄养订单表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN member_id bigint(20) DEFAULT NULL COMMENT '会员ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE boarding_record
  COMMENT='寄养记录表(旧版)',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE cashier_order
  COMMENT='收银订单表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '收银ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE cashier_order_item
  COMMENT='收银订单明细表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE commission_record
  COMMENT='提成记录表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE commission_rule
  COMMENT='提成规则表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '规则ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';

ALTER TABLE coupon
  COMMENT='优惠券表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '优惠券ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记';
