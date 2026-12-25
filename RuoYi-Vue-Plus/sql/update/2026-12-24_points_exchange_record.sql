-- 积分兑换记录表
CREATE TABLE IF NOT EXISTS `points_exchange_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `tenant_id` bigint(20) DEFAULT NULL COMMENT '租户ID',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(4) DEFAULT '0' COMMENT '删除标记',
  `store_id` bigint(20) DEFAULT NULL COMMENT '门店ID',
  `member_id` bigint(20) NOT NULL COMMENT '会员ID',
  `exchange_id` bigint(20) NOT NULL COMMENT '兑换商品ID(points_exchange.id)',
  `exchange_name` varchar(128) DEFAULT NULL COMMENT '兑换名称',
  `points_used` int(11) NOT NULL COMMENT '消耗积分',
  `exchange_type` int(11) DEFAULT NULL COMMENT '兑换类型:1-商品 2-服务 3-优惠券 4-其他',
  `product_id` bigint(20) DEFAULT NULL COMMENT '关联商品ID',
  `quantity` int(11) NOT NULL DEFAULT '1' COMMENT '兑换数量',
  `status` int(11) NOT NULL DEFAULT '1' COMMENT '状态:1-已兑换 2-已撤销',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_exchange_member` (`member_id`),
  KEY `idx_exchange_store` (`store_id`),
  KEY `idx_exchange_record_exchange` (`exchange_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分兑换记录表';
