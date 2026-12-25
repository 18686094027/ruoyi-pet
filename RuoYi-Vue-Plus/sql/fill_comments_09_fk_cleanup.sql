-- ============================================================
-- 全局中文注释补全 - 第1批: 库存/仓库/供应商/排班/采购
-- 规则:
--   1. 主键 id 不改 (用户说的)
--   2. 英文注释 → 改中文
--   3. 外键字段加括号标注关联表主键
--   4. 空注释业务字段补中文
-- ============================================================

-- ========== warehouse 仓库表 ==========
ALTER TABLE warehouse
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '仓库ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '关联店铺ID(sys_dept.dept_id)';

-- ========== supplier 供应商表 ==========
ALTER TABLE supplier
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '供应商ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)';

-- ========== staff_schedule 员工排班表 ==========
ALTER TABLE staff_schedule
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '排班ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(sys_dept.dept_id)',
  MODIFY COLUMN user_id bigint(20) DEFAULT NULL COMMENT '员工用户ID(sys_user.user_id)';

-- ========== stock_in 入库单 ==========
ALTER TABLE stock_in
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '入库单ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN warehouse_id bigint(20) DEFAULT NULL COMMENT '仓库ID(warehouse.id)',
  MODIFY COLUMN product_id bigint(20) DEFAULT NULL COMMENT '商品ID(product.id)',
  MODIFY COLUMN sku_id bigint(20) DEFAULT NULL COMMENT 'SKU规格ID(product_sku.id)',
  MODIFY COLUMN relation_id bigint(20) DEFAULT NULL COMMENT '关联单据ID',
  MODIFY COLUMN supplier_id bigint(20) DEFAULT NULL COMMENT '供应商ID(supplier.id)',
  MODIFY COLUMN operator_id bigint(20) DEFAULT NULL COMMENT '操作人ID(sys_user.user_id)';

-- ========== stock_in_item 入库明细 ==========
ALTER TABLE stock_in_item
  MODIFY COLUMN id bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  MODIFY COLUMN stock_in_id bigint(20) unsigned NOT NULL COMMENT '入库单ID(stock_in.id)',
  MODIFY COLUMN product_id bigint(20) unsigned NOT NULL COMMENT '商品ID(product.id)',
  MODIFY COLUMN sku_id bigint(20) unsigned DEFAULT NULL COMMENT 'SKU规格ID(product_sku.id)';

-- ========== stock_out 出库单 ==========
ALTER TABLE stock_out
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '出库单ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN warehouse_id bigint(20) DEFAULT NULL COMMENT '仓库ID(warehouse.id)',
  MODIFY COLUMN product_id bigint(20) DEFAULT NULL COMMENT '商品ID(product.id)',
  MODIFY COLUMN sku_id bigint(20) DEFAULT NULL COMMENT 'SKU规格ID(product_sku.id)',
  MODIFY COLUMN relation_id bigint(20) DEFAULT NULL COMMENT '关联单据ID',
  MODIFY COLUMN operator_id bigint(20) DEFAULT NULL COMMENT '操作人ID(sys_user.user_id)';

-- ========== stock_out_item 出库明细 ==========
ALTER TABLE stock_out_item
  MODIFY COLUMN id bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  MODIFY COLUMN stock_out_id bigint(20) unsigned NOT NULL COMMENT '出库单ID(stock_out.id)',
  MODIFY COLUMN product_id bigint(20) unsigned NOT NULL COMMENT '商品ID(product.id)',
  MODIFY COLUMN sku_id bigint(20) unsigned DEFAULT NULL COMMENT 'SKU规格ID(product_sku.id)';

-- ========== stock_transfer 调拨单主表 ==========
ALTER TABLE stock_transfer
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '调拨单ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN from_warehouse_id bigint(20) DEFAULT NULL COMMENT '调出仓库ID(warehouse.id)',
  MODIFY COLUMN to_warehouse_id bigint(20) DEFAULT NULL COMMENT '调入仓库ID(warehouse.id)',
  MODIFY COLUMN from_store_id bigint(20) DEFAULT NULL COMMENT '调出店铺ID(sys_dept.dept_id)',
  MODIFY COLUMN to_store_id bigint(20) DEFAULT NULL COMMENT '调入店铺ID(sys_dept.dept_id)',
  MODIFY COLUMN operator_id bigint(20) DEFAULT NULL COMMENT '操作人ID(sys_user.user_id)';

-- ========== stock_transfer_detail 调拨明细 ==========
ALTER TABLE stock_transfer_detail
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN transfer_id bigint(20) DEFAULT NULL COMMENT '调拨单ID(stock_transfer.id)',
  MODIFY COLUMN product_id bigint(20) DEFAULT NULL COMMENT '商品ID(product.id)',
  MODIFY COLUMN sku_id bigint(20) DEFAULT NULL COMMENT 'SKU规格ID(product_sku.id)';

-- ========== stock_check 盘点单主表 ==========
ALTER TABLE stock_check
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '盘点单ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN warehouse_id bigint(20) DEFAULT NULL COMMENT '仓库ID(warehouse.id)',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(sys_dept.dept_id)',
  MODIFY COLUMN operator_id bigint(20) DEFAULT NULL COMMENT '操作人ID(sys_user.user_id)';

-- ========== stock_check_detail 盘点明细 ==========
ALTER TABLE stock_check_detail
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN check_id bigint(20) DEFAULT NULL COMMENT '盘点单ID(stock_check.id)',
  MODIFY COLUMN product_id bigint(20) DEFAULT NULL COMMENT '商品ID(product.id)',
  MODIFY COLUMN sku_id bigint(20) DEFAULT NULL COMMENT 'SKU规格ID(product_sku.id)';

-- ========== stock_check_item 盘点条目 ==========
ALTER TABLE stock_check_item
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '条目ID',
  MODIFY COLUMN stock_check_id bigint(20) NOT NULL COMMENT '盘点单ID(stock_check.id)',
  MODIFY COLUMN product_id bigint(20) NOT NULL COMMENT '商品ID(product.id)',
  MODIFY COLUMN sku_id bigint(20) DEFAULT NULL COMMENT 'SKU规格ID(product_sku.id)';

-- ========== stock_record 库存变动记录 ==========
ALTER TABLE stock_record
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)';

-- ========== purchase_order 采购单 ==========
ALTER TABLE purchase_order
  MODIFY COLUMN id bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '采购单ID',
  MODIFY COLUMN tenant_id bigint(20) unsigned NOT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN supplier_id bigint(20) unsigned DEFAULT NULL COMMENT '供应商ID(supplier.id)',
  MODIFY COLUMN warehouse_id bigint(20) unsigned NOT NULL COMMENT '入库仓库ID(warehouse.id)',
  MODIFY COLUMN operator_id bigint(20) unsigned DEFAULT NULL COMMENT '操作人ID(sys_user.user_id)',
  MODIFY COLUMN auditor_id bigint(20) unsigned DEFAULT NULL COMMENT '审核人ID(sys_user.user_id)';

-- ========== purchase_order_item 采购明细 ==========
ALTER TABLE purchase_order_item
  MODIFY COLUMN id bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  MODIFY COLUMN purchase_id bigint(20) unsigned NOT NULL COMMENT '采购单ID(purchase_order.id)',
  MODIFY COLUMN product_id bigint(20) unsigned NOT NULL COMMENT '商品ID(product.id)',
  MODIFY COLUMN sku_id bigint(20) unsigned DEFAULT NULL COMMENT 'SKU规格ID(product_sku.id)';
