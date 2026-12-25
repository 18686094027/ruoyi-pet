-- 为收银订单表补充 store_id 字段，用于按部门/店铺隔离
ALTER TABLE cashier_order ADD COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(部门ID)' AFTER member_id;

-- 历史数据回填：按会员所属店铺填充，无会员的按创建人所属店铺填充
UPDATE cashier_order o JOIN member m ON o.member_id = m.id SET o.store_id = m.store_id WHERE o.store_id IS NULL AND o.member_id IS NOT NULL;

-- 建议索引
CREATE INDEX idx_cashier_order_store_id ON cashier_order(store_id);
