-- 为 pet 表补充 store_id 字段，用于宠物档案按部门/店铺隔离
ALTER TABLE pet
  ADD COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(部门ID)' AFTER member_id;

-- 历史数据回填：按会员所属店铺填充
UPDATE pet p
JOIN member m ON p.member_id = m.id
SET p.store_id = m.store_id
WHERE p.store_id IS NULL;

-- 建议索引
CREATE INDEX idx_pet_store_id ON pet(store_id);
