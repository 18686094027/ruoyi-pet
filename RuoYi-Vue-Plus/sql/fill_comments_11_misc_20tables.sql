-- ============================================================
-- 全局中文注释补全 - 第3批: 广告/佣金/优惠券/直播宠物/会员日志/宠物健康/积分/促销/提醒
-- 规则:
--   1. 主键 id 不改
--   2. 列名当注释的 → 改成有意义的中文
--   3. 外键字段加括号标注关联表
-- ============================================================

-- ========== ad 广告表 ==========
ALTER TABLE ad
  MODIFY COLUMN title varchar(255) DEFAULT NULL COMMENT '广告标题',
  MODIFY COLUMN image_url varchar(500) DEFAULT NULL COMMENT '广告图片URL',
  MODIFY COLUMN link_url varchar(500) DEFAULT NULL COMMENT '跳转链接URL',
  MODIFY COLUMN description varchar(500) DEFAULT NULL COMMENT '广告描述',
  MODIFY COLUMN sort_order int(11) DEFAULT NULL COMMENT '排序序号(越小越靠前)',
  MODIFY COLUMN status int(11) DEFAULT NULL COMMENT '状态:0-禁用 1-启用',
  MODIFY COLUMN start_time datetime DEFAULT NULL COMMENT '投放开始时间',
  MODIFY COLUMN end_time datetime DEFAULT NULL COMMENT '投放结束时间';

-- ========== ad_placement 广告投放表 ==========
ALTER TABLE ad_placement
  MODIFY COLUMN ad_id bigint(20) DEFAULT NULL COMMENT '广告ID(ad.id)',
  MODIFY COLUMN position_id bigint(20) DEFAULT NULL COMMENT '广告位ID(ad_position.id)',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(sys_dept.dept_id)',
  MODIFY COLUMN sort_order int(11) DEFAULT NULL COMMENT '投放排序',
  MODIFY COLUMN start_time datetime DEFAULT NULL COMMENT '投放开始时间',
  MODIFY COLUMN end_time datetime DEFAULT NULL COMMENT '投放结束时间',
  MODIFY COLUMN status int(11) DEFAULT NULL COMMENT '状态:0-下线 1-上线';

-- ========== ad_position 广告位表 ==========
ALTER TABLE ad_position
  MODIFY COLUMN code varchar(64) DEFAULT NULL COMMENT '广告位编码',
  MODIFY COLUMN name varchar(128) DEFAULT NULL COMMENT '广告位名称',
  MODIFY COLUMN description varchar(255) DEFAULT NULL COMMENT '广告位描述',
  MODIFY COLUMN max_items int(11) DEFAULT NULL COMMENT '最多同时展示数量',
  MODIFY COLUMN status int(11) DEFAULT NULL COMMENT '状态:0-禁用 1-启用';

-- ========== boarding_record 寄养记录表 ==========
ALTER TABLE boarding_record
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记:0-存在 1-已删除',
  MODIFY COLUMN boarding_id bigint(20) DEFAULT NULL COMMENT '寄养单ID(boarding_order.id)',
  MODIFY COLUMN record_time datetime DEFAULT NULL COMMENT '记录时间',
  MODIFY COLUMN record_type int(11) DEFAULT NULL COMMENT '记录类型:1-日常 2-喂食 3-遛狗 4-医疗 5-其他',
  MODIFY COLUMN content varchar(500) DEFAULT NULL COMMENT '记录内容',
  MODIFY COLUMN operator_id bigint(20) DEFAULT NULL COMMENT '操作人ID(sys_user.user_id)',
  MODIFY COLUMN operator_name varchar(64) DEFAULT NULL COMMENT '操作人姓名',
  MODIFY COLUMN images varchar(1000) DEFAULT NULL COMMENT '记录图片(JSON数组)',
  MODIFY COLUMN order_no varchar(32) DEFAULT NULL COMMENT '寄养单号',
  MODIFY COLUMN pet_name varchar(64) DEFAULT NULL COMMENT '宠物名称(冗余)',
  MODIFY COLUMN feeder_name varchar(64) DEFAULT NULL COMMENT '喂食员姓名';

-- ========== commission_record 佣金记录表 ==========
ALTER TABLE commission_record
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记:0-存在 1-已删除',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(sys_dept.dept_id)',
  MODIFY COLUMN user_id bigint(20) DEFAULT NULL COMMENT '用户ID(sys_user.user_id)',
  MODIFY COLUMN user_name varchar(64) DEFAULT NULL COMMENT '用户姓名(冗余)',
  MODIFY COLUMN source_order_id bigint(20) DEFAULT NULL COMMENT '来源订单ID',
  MODIFY COLUMN source_order_no varchar(32) DEFAULT NULL COMMENT '来源订单号',
  MODIFY COLUMN source_order_type int(11) DEFAULT NULL COMMENT '来源订单类型',
  MODIFY COLUMN rule_id bigint(20) DEFAULT NULL COMMENT '佣金规则ID(commission_rule.id)',
  MODIFY COLUMN rule_name varchar(128) DEFAULT NULL COMMENT '佣金规则名称(冗余)',
  MODIFY COLUMN source_amount decimal(12,2) DEFAULT NULL COMMENT '佣金计算基数金额',
  MODIFY COLUMN commission_amount decimal(12,2) DEFAULT NULL COMMENT '佣金金额',
  MODIFY COLUMN settle_date date DEFAULT NULL COMMENT '结算日期',
  MODIFY COLUMN settle_status int(11) DEFAULT NULL COMMENT '结算状态:0-未结算 1-已结算',
  MODIFY COLUMN remark varchar(255) DEFAULT NULL COMMENT '备注';

-- ========== commission_rule 佣金规则表 ==========
ALTER TABLE commission_rule
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记:0-存在 1-已删除',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(sys_dept.dept_id)',
  MODIFY COLUMN rule_name varchar(128) DEFAULT NULL COMMENT '规则名称',
  MODIFY COLUMN rule_type int(11) DEFAULT NULL COMMENT '规则类型',
  MODIFY COLUMN item_type int(11) DEFAULT NULL COMMENT '适用项目类型',
  MODIFY COLUMN item_id bigint(20) DEFAULT NULL COMMENT '适用项目ID',
  MODIFY COLUMN item_name varchar(128) DEFAULT NULL COMMENT '适用项目名称(冗余)',
  MODIFY COLUMN rate decimal(5,4) DEFAULT NULL COMMENT '佣金比例(0~1)',
  MODIFY COLUMN fixed_amount decimal(12,2) DEFAULT NULL COMMENT '固定佣金金额',
  MODIFY COLUMN scope_type int(11) DEFAULT NULL COMMENT '适用范围',
  MODIFY COLUMN user_id bigint(20) DEFAULT NULL COMMENT '指定用户ID(sys_user.user_id)',
  MODIFY COLUMN remark varchar(255) DEFAULT NULL COMMENT '备注',
  MODIFY COLUMN status int(11) DEFAULT NULL COMMENT '状态:0-禁用 1-启用';

-- ========== coupon 优惠券表 ==========
ALTER TABLE coupon
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记:0-存在 1-已删除',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(sys_dept.dept_id)',
  MODIFY COLUMN coupon_name varchar(128) DEFAULT NULL COMMENT '优惠券名称',
  MODIFY COLUMN coupon_code varchar(64) DEFAULT NULL COMMENT '优惠券编码',
  MODIFY COLUMN coupon_type int(11) DEFAULT NULL COMMENT '优惠券类型',
  MODIFY COLUMN amount decimal(12,2) DEFAULT NULL COMMENT '固定减免金额',
  MODIFY COLUMN min_amount decimal(12,2) DEFAULT NULL COMMENT '最低消费金额',
  MODIFY COLUMN discount_rate decimal(5,4) DEFAULT NULL COMMENT '折扣率(0~1)',
  MODIFY COLUMN total_count int(11) DEFAULT NULL COMMENT '发放总数量',
  MODIFY COLUMN used_count int(11) DEFAULT NULL COMMENT '已使用数量',
  MODIFY COLUMN received_count int(11) DEFAULT NULL COMMENT '已领取数量',
  MODIFY COLUMN start_time datetime DEFAULT NULL COMMENT '有效期开始时间',
  MODIFY COLUMN end_time datetime DEFAULT NULL COMMENT '有效期结束时间',
  MODIFY COLUMN per_limit int(11) DEFAULT NULL COMMENT '每人限领数量',
  MODIFY COLUMN applicable_type int(11) DEFAULT NULL COMMENT '适用范围类型',
  MODIFY COLUMN applicable_ids varchar(500) DEFAULT NULL COMMENT '适用范围ID列表(JSON)',
  MODIFY COLUMN description varchar(500) DEFAULT NULL COMMENT '优惠券描述/使用说明',
  MODIFY COLUMN status int(11) DEFAULT NULL COMMENT '状态:0-已下架 1-上架中';

-- ========== live_pet 直播宠物表 ==========
ALTER TABLE live_pet
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(sys_dept.dept_id)',
  MODIFY COLUMN pet_name varchar(64) DEFAULT NULL COMMENT '宠物昵称',
  MODIFY COLUMN pet_type int(11) DEFAULT NULL COMMENT '宠物类型:1-狗 2-猫 3-兔 4-其他',
  MODIFY COLUMN breed varchar(64) DEFAULT NULL COMMENT '品种',
  MODIFY COLUMN gender varchar(16) DEFAULT NULL COMMENT '性别:公/母',
  MODIFY COLUMN birthday datetime DEFAULT NULL COMMENT '生日',
  MODIFY COLUMN weight decimal(12,2) DEFAULT NULL COMMENT '体重(kg)',
  MODIFY COLUMN color varchar(64) DEFAULT NULL COMMENT '毛色',
  MODIFY COLUMN cost_price decimal(12,2) DEFAULT NULL COMMENT '成本价',
  MODIFY COLUMN sale_price decimal(12,2) DEFAULT NULL COMMENT '售价',
  MODIFY COLUMN source_type int(11) DEFAULT NULL COMMENT '来源类型:1-自繁 2-外购 3-寄养',
  MODIFY COLUMN supplier_name varchar(128) DEFAULT NULL COMMENT '供应商名称',
  MODIFY COLUMN purchase_date datetime DEFAULT NULL COMMENT '购入日期',
  MODIFY COLUMN health_status int(11) DEFAULT NULL COMMENT '健康状态:1-健康 2-待观察 3-患病 4-康复中',
  MODIFY COLUMN health_desc varchar(500) DEFAULT NULL COMMENT '健康状况描述',
  MODIFY COLUMN main_image varchar(500) DEFAULT NULL COMMENT '主图URL',
  MODIFY COLUMN images varchar(2000) DEFAULT NULL COMMENT '图片列表(JSON数组)',
  MODIFY COLUMN stock_status int(11) DEFAULT NULL COMMENT '库存状态:1-在库 2-已售 3-已预订',
  MODIFY COLUMN remark varchar(255) DEFAULT NULL COMMENT '备注';

-- ========== member_balance_log 会员余额变动日志 ==========
ALTER TABLE member_balance_log
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记:0-存在 1-已删除',
  MODIFY COLUMN amount decimal(12,2) DEFAULT NULL COMMENT '变动金额(正-增加 负-减少)',
  MODIFY COLUMN balance decimal(12,2) DEFAULT NULL COMMENT '变动后余额',
  MODIFY COLUMN type int(11) DEFAULT NULL COMMENT '变动类型',
  MODIFY COLUMN source int(11) DEFAULT NULL COMMENT '来源类型',
  MODIFY COLUMN pay_type int(11) DEFAULT NULL COMMENT '支付方式',
  MODIFY COLUMN gift_amount decimal(12,2) DEFAULT NULL COMMENT '赠送金额',
  MODIFY COLUMN order_no varchar(32) DEFAULT NULL COMMENT '关联订单号',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(sys_dept.dept_id)',
  MODIFY COLUMN operator_id bigint(20) DEFAULT NULL COMMENT '操作人ID(sys_user.user_id)',
  MODIFY COLUMN operator_name varchar(64) DEFAULT NULL COMMENT '操作人姓名(冗余)',
  MODIFY COLUMN remark varchar(255) DEFAULT NULL COMMENT '备注',
  MODIFY COLUMN type_name varchar(64) DEFAULT NULL COMMENT '变动类型名称(冗余)',
  MODIFY COLUMN source_name varchar(64) DEFAULT NULL COMMENT '来源名称(冗余)';

-- ========== member_card_use_log 会员卡使用日志 ==========
ALTER TABLE member_card_use_log
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记:0-存在 1-已删除',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(sys_dept.dept_id)',
  MODIFY COLUMN order_id bigint(20) DEFAULT NULL COMMENT '关联订单ID(order.id)',
  MODIFY COLUMN order_no varchar(32) DEFAULT NULL COMMENT '关联订单号',
  MODIFY COLUMN staff_id bigint(20) DEFAULT NULL COMMENT '服务人员ID(sys_user.user_id)',
  MODIFY COLUMN staff_name varchar(64) DEFAULT NULL COMMENT '服务人员姓名(冗余)',
  MODIFY COLUMN used_times int(11) DEFAULT NULL COMMENT '本次使用次数',
  MODIFY COLUMN use_time datetime DEFAULT NULL COMMENT '使用时间',
  MODIFY COLUMN remark varchar(255) DEFAULT NULL COMMENT '备注';

-- ========== member_coupon 会员持有优惠券表 ==========
ALTER TABLE member_coupon
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(sys_dept.dept_id)',
  MODIFY COLUMN coupon_name varchar(128) DEFAULT NULL COMMENT '优惠券名称(冗余)',
  MODIFY COLUMN coupon_type int(11) DEFAULT NULL COMMENT '优惠券类型(冗余)',
  MODIFY COLUMN amount decimal(12,2) DEFAULT NULL COMMENT '固定减免金额(冗余)',
  MODIFY COLUMN min_amount decimal(12,2) DEFAULT NULL COMMENT '最低消费金额(冗余)',
  MODIFY COLUMN receive_time datetime DEFAULT NULL COMMENT '领取时间',
  MODIFY COLUMN expire_time datetime DEFAULT NULL COMMENT '过期时间',
  MODIFY COLUMN use_time datetime DEFAULT NULL COMMENT '使用时间',
  MODIFY COLUMN use_order_id bigint(20) DEFAULT NULL COMMENT '使用时关联订单ID',
  MODIFY COLUMN status int(11) DEFAULT NULL COMMENT '状态:0-未使用 1-已使用 2-已过期';

-- ========== pet_deworm_record 宠物驱虫记录 ==========
ALTER TABLE pet_deworm_record
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记:0-存在 1-已删除';

-- ========== pet_health_record 宠物健康档案 ==========
ALTER TABLE pet_health_record
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记:0-存在 1-已删除';

-- ========== pet_vaccine_record 宠物疫苗记录 ==========
ALTER TABLE pet_vaccine_record
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记:0-存在 1-已删除';

-- ========== pet_weight_record 宠物体重记录 ==========
ALTER TABLE pet_weight_record
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID(sys_tenant.id)',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记:0-存在 1-已删除';

-- ========== points_exchange 积分兑换表 ==========
ALTER TABLE points_exchange
  MODIFY COLUMN exchange_name varchar(128) DEFAULT NULL COMMENT '兑换名称',
  MODIFY COLUMN exchange_type int(11) DEFAULT NULL COMMENT '兑换类型:1-商品 2-服务 3-优惠券 4-其他',
  MODIFY COLUMN product_id bigint(20) DEFAULT NULL COMMENT '关联商品ID(product.id)',
  MODIFY COLUMN points_required int(11) DEFAULT NULL COMMENT '所需积分',
  MODIFY COLUMN cost_price decimal(12,2) DEFAULT NULL COMMENT '成本价',
  MODIFY COLUMN stock int(11) DEFAULT NULL COMMENT '库存数量',
  MODIFY COLUMN exchanged_count int(11) DEFAULT NULL COMMENT '已兑换次数',
  MODIFY COLUMN image varchar(500) DEFAULT NULL COMMENT '商品图片URL',
  MODIFY COLUMN description varchar(500) DEFAULT NULL COMMENT '兑换描述',
  MODIFY COLUMN status int(11) DEFAULT NULL COMMENT '状态:0-已下架 1-上架中';

-- ========== points_rule 积分规则表 ==========
ALTER TABLE points_rule
  MODIFY COLUMN rule_name varchar(128) DEFAULT NULL COMMENT '规则名称',
  MODIFY COLUMN rule_type int(11) DEFAULT NULL COMMENT '规则类型:1-消费返积分 2-签到 3-任务 4-其他',
  MODIFY COLUMN points_value int(11) DEFAULT NULL COMMENT '每次获取积分值',
  MODIFY COLUMN description varchar(500) DEFAULT NULL COMMENT '规则描述',
  MODIFY COLUMN status int(11) DEFAULT NULL COMMENT '状态:0-禁用 1-启用';

-- ========== promotion_activity 促销活动表 ==========
ALTER TABLE promotion_activity
  MODIFY COLUMN activity_name varchar(128) DEFAULT NULL COMMENT '活动名称',
  MODIFY COLUMN activity_type int(11) DEFAULT NULL COMMENT '活动类型:1-满减 2-打折 3-第二件半价 4-买赠',
  MODIFY COLUMN start_time datetime DEFAULT NULL COMMENT '活动开始时间',
  MODIFY COLUMN end_time datetime DEFAULT NULL COMMENT '活动结束时间',
  MODIFY COLUMN min_amount decimal(12,2) DEFAULT NULL COMMENT '最低消费金额(满减用)',
  MODIFY COLUMN discount_amount decimal(12,2) DEFAULT NULL COMMENT '优惠金额/折扣',
  MODIFY COLUMN status int(11) DEFAULT NULL COMMENT '状态:0-未开始 1-进行中 2-已结束 3-已取消',
  MODIFY COLUMN description varchar(500) DEFAULT NULL COMMENT '活动描述',
  MODIFY COLUMN applicable_ids varchar(500) DEFAULT NULL COMMENT '适用范围ID列表(JSON)';

-- ========== reminder_message 提醒消息表 ==========
ALTER TABLE reminder_message
  MODIFY COLUMN reminder_type int(11) DEFAULT NULL COMMENT '提醒类型',
  MODIFY COLUMN title varchar(128) DEFAULT NULL COMMENT '消息标题',
  MODIFY COLUMN content varchar(500) DEFAULT NULL COMMENT '消息内容',
  MODIFY COLUMN target_user_id bigint(20) DEFAULT NULL COMMENT '目标用户ID(sys_user.user_id)',
  MODIFY COLUMN target_member_id bigint(20) DEFAULT NULL COMMENT '目标会员ID(member.id)',
  MODIFY COLUMN related_id bigint(20) DEFAULT NULL COMMENT '关联业务ID',
  MODIFY COLUMN related_no varchar(32) DEFAULT NULL COMMENT '关联业务单号',
  MODIFY COLUMN scheduled_time datetime DEFAULT NULL COMMENT '计划发送时间',
  MODIFY COLUMN sent_time datetime DEFAULT NULL COMMENT '实际发送时间',
  MODIFY COLUMN send_status int(11) DEFAULT NULL COMMENT '发送状态:0-待发送 1-发送中 2-已发送 3-发送失败',
  MODIFY COLUMN read_status int(11) DEFAULT NULL COMMENT '阅读状态:0-未读 1-已读',
  MODIFY COLUMN channel varchar(32) DEFAULT NULL COMMENT '发送渠道:WECHAT/APP/SMS/EMAIL/IN_APP';

-- ========== reminder_setting 提醒设置表 ==========
ALTER TABLE reminder_setting
  MODIFY COLUMN reminder_type int(11) DEFAULT NULL COMMENT '提醒类型',
  MODIFY COLUMN type_name varchar(64) DEFAULT NULL COMMENT '提醒类型名称(冗余)',
  MODIFY COLUMN enabled int(11) DEFAULT NULL COMMENT '是否启用:0-禁用 1-启用',
  MODIFY COLUMN advance_days int(11) DEFAULT NULL COMMENT '提前天数',
  MODIFY COLUMN advance_hours int(11) DEFAULT NULL COMMENT '提前小时数',
  MODIFY COLUMN channels varchar(128) DEFAULT NULL COMMENT '发送渠道(JSON数组)',
  MODIFY COLUMN template varchar(500) DEFAULT NULL COMMENT '消息模板',
  MODIFY COLUMN remark varchar(255) DEFAULT NULL COMMENT '备注';
