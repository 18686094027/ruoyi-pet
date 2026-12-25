-- 为宠物健康相关表补充 store_id 字段，用于按部门/店铺隔离
ALTER TABLE pet_vaccine_record ADD COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(部门ID)' AFTER pet_id;
ALTER TABLE pet_deworm_record ADD COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(部门ID)' AFTER pet_id;
ALTER TABLE pet_weight_record ADD COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(部门ID)' AFTER pet_id;
ALTER TABLE pet_health_record ADD COLUMN store_id bigint(20) DEFAULT NULL COMMENT '店铺ID(部门ID)' AFTER pet_id;

-- 历史数据回填：按宠物所属店铺填充
UPDATE pet_vaccine_record r JOIN pet p ON r.pet_id = p.id SET r.store_id = p.store_id WHERE r.store_id IS NULL;
UPDATE pet_deworm_record r JOIN pet p ON r.pet_id = p.id SET r.store_id = p.store_id WHERE r.store_id IS NULL;
UPDATE pet_weight_record r JOIN pet p ON r.pet_id = p.id SET r.store_id = p.store_id WHERE r.store_id IS NULL;
UPDATE pet_health_record r JOIN pet p ON r.pet_id = p.id SET r.store_id = p.store_id WHERE r.store_id IS NULL;

-- 建议索引
CREATE INDEX idx_pet_vaccine_store_id ON pet_vaccine_record(store_id);
CREATE INDEX idx_pet_deworm_store_id ON pet_deworm_record(store_id);
CREATE INDEX idx_pet_weight_store_id ON pet_weight_record(store_id);
CREATE INDEX idx_pet_health_store_id ON pet_health_record(store_id);
