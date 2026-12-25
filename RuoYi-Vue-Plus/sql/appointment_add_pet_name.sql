ALTER TABLE appointment
ADD COLUMN pet_name varchar(100) DEFAULT NULL COMMENT '宠物名称冗余（关联pet失败时直接存名称）' AFTER pet_id;

ALTER TABLE appointment
ADD COLUMN member_phone varchar(20) DEFAULT NULL COMMENT '会员手机号冗余（关联member失败时直接存手机号）' AFTER member_id;
