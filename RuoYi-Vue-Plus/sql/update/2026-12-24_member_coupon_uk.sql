-- 会员优惠券一人一张唯一索引（防重复领取）
-- 先清理可能存在的重复数据，再加唯一索引
DELETE mc1 FROM member_coupon mc1
INNER JOIN member_coupon mc2
ON mc1.member_id = mc2.member_id
  AND mc1.coupon_id = mc2.coupon_id
  AND mc1.id < mc2.id;

ALTER TABLE member_coupon ADD UNIQUE KEY uk_member_coupon (member_id, coupon_id);
