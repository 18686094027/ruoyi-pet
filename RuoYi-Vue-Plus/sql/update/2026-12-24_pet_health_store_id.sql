-- 1) 补列
ALTER TABLE pet_vaccine_record ADD COLUMN store_id BIGINT NULL COMMENT '门店ID' AFTER pet_id,
  ADD INDEX idx_vaccine_store (store_id);
ALTER TABLE pet_deworm_record  ADD COLUMN store_id BIGINT NULL COMMENT '门店ID' AFTER pet_id,
  ADD INDEX idx_deworm_store (store_id);
ALTER TABLE pet_health_record  ADD COLUMN store_id BIGINT NULL COMMENT '门店ID' AFTER pet_id,
  ADD INDEX idx_health_store (store_id);
ALTER TABLE pet_weight_record  ADD COLUMN store_id BIGINT NULL COMMENT '门店ID' AFTER pet_id,
  ADD INDEX idx_weight_store (store_id);

-- 2) 回填（按宠物归属门店，否则加列后老数据会被门店隔离过滤掉、页面查不到）
UPDATE pet_vaccine_record r JOIN pet p ON r.pet_id = p.id SET r.store_id = p.store_id WHERE r.store_id IS NULL;
UPDATE pet_deworm_record  r JOIN pet p ON r.pet_id = p.id SET r.store_id = p.store_id WHERE r.store_id IS NULL;
UPDATE pet_health_record  r JOIN pet p ON r.pet_id = p.id SET r.store_id = p.store_id WHERE r.store_id IS NULL;
UPDATE pet_weight_record  r JOIN pet p ON r.pet_id = p.id SET r.store_id = p.store_id WHERE r.store_id IS NULL;
