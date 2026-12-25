-- 积分按店铺独立核算迁移脚本
-- 将 member_store_account 表增加 points 字段，各店积分独立

ALTER TABLE member_store_account
  ADD COLUMN points int(11) NOT NULL DEFAULT 0 COMMENT '本店积分' AFTER order_count;

-- 可选：将 member 表已有积分按首次充值店铺迁移（如需保留历史积分，请根据业务调整）
-- UPDATE member_store_account a
--   JOIN member m ON a.member_id = m.id
--   SET a.points = m.points
--   WHERE a.points = 0 AND m.points > 0
--   AND a.id = (SELECT MIN(id) FROM member_store_account WHERE member_id = a.member_id);
