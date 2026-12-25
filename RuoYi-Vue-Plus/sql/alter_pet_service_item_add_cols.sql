ALTER TABLE pet_service_item
  ADD COLUMN member_price decimal(12,2) DEFAULT NULL COMMENT '会员价' AFTER price,
  ADD COLUMN unit varchar(16) DEFAULT NULL COMMENT '计价单位(次/只/组)' AFTER duration,
  ADD COLUMN commission_rate decimal(5,2) DEFAULT NULL COMMENT '提成比率(%)' AFTER unit;
