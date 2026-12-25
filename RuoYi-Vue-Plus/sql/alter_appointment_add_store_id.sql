-- 为 appointment 表补充 store_id 字段，用于预约按部门/店铺隔离
ALTER TABLE appointment
  ADD COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(部门ID)' AFTER member_id;

-- 历史数据回填：按会员所属店铺填充
UPDATE appointment a
JOIN member m ON a.member_id = m.id
SET a.store_id = m.store_id
WHERE a.store_id IS NULL;

-- 建议索引
CREATE INDEX idx_appointment_store_id ON appointment(store_id);
