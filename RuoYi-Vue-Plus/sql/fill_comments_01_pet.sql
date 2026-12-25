-- ============================================================
-- 宠物相关表注释 (修正版 - 基于实际列名)
-- ============================================================

ALTER TABLE pet
  COMMENT='宠物档案表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '宠物ID',
  MODIFY COLUMN tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  MODIFY COLUMN member_id bigint(20) DEFAULT NULL COMMENT '所属会员ID',
  MODIFY COLUMN pet_no varchar(32) DEFAULT NULL COMMENT '宠物编号',
  MODIFY COLUMN name varchar(64) NOT NULL COMMENT '宠物名字',
  MODIFY COLUMN pet_type tinyint(4) DEFAULT NULL COMMENT '宠物类型:1-猫 2-狗 3-其他',
  MODIFY COLUMN breed varchar(64) DEFAULT NULL COMMENT '品种',
  MODIFY COLUMN gender tinyint(4) DEFAULT NULL COMMENT '性别:0-母 1-公',
  MODIFY COLUMN birthday date DEFAULT NULL COMMENT '生日',
  MODIFY COLUMN age int(11) DEFAULT NULL COMMENT '年龄(月)',
  MODIFY COLUMN color varchar(64) DEFAULT NULL COMMENT '毛色',
  MODIFY COLUMN weight decimal(10,2) DEFAULT NULL COMMENT '体重(kg)',
  MODIFY COLUMN is_sterilized tinyint(4) DEFAULT 0 COMMENT '是否绝育:0-否 1-是',
  MODIFY COLUMN sterilized_time datetime DEFAULT NULL COMMENT '绝育时间',
  MODIFY COLUMN chip_no varchar(64) DEFAULT NULL COMMENT '芯片号',
  MODIFY COLUMN avatar varchar(255) DEFAULT NULL COMMENT '头像',
  MODIFY COLUMN description varchar(500) DEFAULT NULL COMMENT '描述/备注',
  MODIFY COLUMN status tinyint(4) DEFAULT 1 COMMENT '状态:0-禁用 1-正常',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  MODIFY COLUMN deleted tinyint(4) DEFAULT 0 COMMENT '删除标记:0-正常 1-已删除';

ALTER TABLE pet_vaccine_record
  COMMENT='疫苗接种记录表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  MODIFY COLUMN pet_id bigint(20) NOT NULL COMMENT '宠物ID',
  MODIFY COLUMN vaccine_name varchar(128) NOT NULL COMMENT '疫苗名称',
  MODIFY COLUMN vaccine_type varchar(32) DEFAULT NULL COMMENT '疫苗类型:1-狂犬 2-猫三联 3-猫五联 4-狗四联 5-狗六联',
  MODIFY COLUMN vaccine_date date DEFAULT NULL COMMENT '接种日期',
  MODIFY COLUMN expire_date date DEFAULT NULL COMMENT '到期日期',
  MODIFY COLUMN batch_no varchar(64) DEFAULT NULL COMMENT '批号',
  MODIFY COLUMN operator_id bigint(20) DEFAULT NULL COMMENT '操作人ID',
  MODIFY COLUMN operator_name varchar(64) DEFAULT NULL COMMENT '接种医生',
  MODIFY COLUMN reaction varchar(500) DEFAULT NULL COMMENT '接种反应',
  MODIFY COLUMN remark varchar(255) DEFAULT NULL COMMENT '备注',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

ALTER TABLE pet_deworm_record
  COMMENT='驱虫记录表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  MODIFY COLUMN pet_id bigint(20) NOT NULL COMMENT '宠物ID',
  MODIFY COLUMN deworm_type tinyint(4) DEFAULT NULL COMMENT '驱虫类型:1-体内 2-体外 3-体内外',
  MODIFY COLUMN medicine_name varchar(128) DEFAULT NULL COMMENT '驱虫药名称',
  MODIFY COLUMN dosage varchar(100) DEFAULT NULL COMMENT '剂量',
  MODIFY COLUMN deworm_date date DEFAULT NULL COMMENT '驱虫日期',
  MODIFY COLUMN next_deworm_date date DEFAULT NULL COMMENT '下次驱虫日期',
  MODIFY COLUMN operator_id bigint(20) DEFAULT NULL COMMENT '操作人ID',
  MODIFY COLUMN operator_name varchar(64) DEFAULT NULL COMMENT '操作人',
  MODIFY COLUMN remark varchar(255) DEFAULT NULL COMMENT '备注',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

ALTER TABLE pet_weight_record
  COMMENT='宠物体重记录表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  MODIFY COLUMN pet_id bigint(20) NOT NULL COMMENT '宠物ID',
  MODIFY COLUMN weight decimal(10,2) NOT NULL COMMENT '体重(kg)',
  MODIFY COLUMN record_date date DEFAULT NULL COMMENT '测量日期',
  MODIFY COLUMN remark varchar(255) DEFAULT NULL COMMENT '备注',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

ALTER TABLE pet_health_record
  COMMENT='健康/就诊记录表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  MODIFY COLUMN pet_id bigint(20) NOT NULL COMMENT '宠物ID',
  MODIFY COLUMN record_title varchar(128) DEFAULT NULL COMMENT '记录标题',
  MODIFY COLUMN record_type tinyint(4) DEFAULT NULL COMMENT '记录类型:1-体检 2-就诊 3-手术 4-住院',
  MODIFY COLUMN diagnosis varchar(500) DEFAULT NULL COMMENT '诊断结果',
  MODIFY COLUMN symptom varchar(500) DEFAULT NULL COMMENT '症状描述',
  MODIFY COLUMN treatment varchar(500) DEFAULT NULL COMMENT '治疗方案',
  MODIFY COLUMN visit_date date DEFAULT NULL COMMENT '就诊日期',
  MODIFY COLUMN hospital_name varchar(128) DEFAULT NULL COMMENT '就诊医院',
  MODIFY COLUMN operator_id bigint(20) DEFAULT NULL COMMENT '医生ID',
  MODIFY COLUMN operator_name varchar(64) DEFAULT NULL COMMENT '医生姓名',
  MODIFY COLUMN attachments varchar(1000) DEFAULT NULL COMMENT '附件(JSON)',
  MODIFY COLUMN cost decimal(12,2) DEFAULT NULL COMMENT '费用(元)',
  MODIFY COLUMN recovered tinyint(1) DEFAULT 0 COMMENT '是否康复:0-未康复 1-已康复',
  MODIFY COLUMN remark varchar(255) DEFAULT NULL COMMENT '备注',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

ALTER TABLE pet_grooming
  COMMENT='美容记录表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  MODIFY COLUMN pet_id bigint(20) DEFAULT NULL COMMENT '宠物ID',
  MODIFY COLUMN member_id bigint(20) DEFAULT NULL COMMENT '会员ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN grooming_type tinyint(4) DEFAULT NULL COMMENT '美容类型:1-洗澡 2-剪毛 3-造型 4-SPA',
  MODIFY COLUMN item_name varchar(128) DEFAULT NULL COMMENT '服务项目',
  MODIFY COLUMN operator_id bigint(20) DEFAULT NULL COMMENT '美容师ID',
  MODIFY COLUMN operator_name varchar(64) DEFAULT NULL COMMENT '美容师',
  MODIFY COLUMN start_time datetime DEFAULT NULL COMMENT '开始时间',
  MODIFY COLUMN end_time datetime DEFAULT NULL COMMENT '结束时间',
  MODIFY COLUMN price decimal(12,2) DEFAULT NULL COMMENT '费用',
  MODIFY COLUMN status tinyint(4) DEFAULT NULL COMMENT '状态:0-进行中 1-已完成 2-已取消',
  MODIFY COLUMN remark varchar(255) DEFAULT NULL COMMENT '备注',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

ALTER TABLE pet_boarding
  COMMENT='寄养记录表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  MODIFY COLUMN pet_id bigint(20) DEFAULT NULL COMMENT '宠物ID',
  MODIFY COLUMN member_id bigint(20) DEFAULT NULL COMMENT '会员ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN room_id bigint(20) DEFAULT NULL COMMENT '房间ID',
  MODIFY COLUMN check_in datetime DEFAULT NULL COMMENT '入住时间',
  MODIFY COLUMN check_out datetime DEFAULT NULL COMMENT '离店时间',
  MODIFY COLUMN planned_days int(11) DEFAULT NULL COMMENT '预计天数',
  MODIFY COLUMN actual_days int(11) DEFAULT NULL COMMENT '实际天数',
  MODIFY COLUMN daily_price decimal(10,2) DEFAULT NULL COMMENT '日单价',
  MODIFY COLUMN total_amount decimal(12,2) DEFAULT NULL COMMENT '总费用',
  MODIFY COLUMN status tinyint(4) DEFAULT NULL COMMENT '状态:0-待入住 1-已入住 2-已离店 3-已取消',
  MODIFY COLUMN remark varchar(255) DEFAULT NULL COMMENT '备注',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

ALTER TABLE boarding_room
  COMMENT='寄养房间表',
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '房间ID',
  MODIFY COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID',
  MODIFY COLUMN room_no varchar(32) DEFAULT NULL COMMENT '房间编号',
  MODIFY COLUMN room_name varchar(64) DEFAULT NULL COMMENT '房间名称',
  MODIFY COLUMN room_type tinyint(4) DEFAULT NULL COMMENT '房间类型:1-标准间 2-豪华间 3-套房',
  MODIFY COLUMN pet_type tinyint(4) DEFAULT NULL COMMENT '适用宠物:1-猫 2-狗 3-通用',
  MODIFY COLUMN capacity int(11) DEFAULT 1 COMMENT '可容纳宠物数',
  MODIFY COLUMN price decimal(10,2) DEFAULT NULL COMMENT '日单价',
  MODIFY COLUMN status tinyint(4) DEFAULT 0 COMMENT '状态:0-空闲 1-使用中 2-维护中',
  MODIFY COLUMN remark varchar(255) DEFAULT NULL COMMENT '备注',
  MODIFY COLUMN created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';
