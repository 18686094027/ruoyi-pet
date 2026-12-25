ALTER TABLE live_pet
  ADD COLUMN pet_no varchar(64) NULL COMMENT '活体编号' AFTER deleted;

ALTER TABLE live_sale_order
  ADD COLUMN pet_no varchar(64) NULL COMMENT '活体编号(冗余)' AFTER live_pet_id;

UPDATE live_pet SET pet_no = CONCAT('L', LPAD(id, 6, '0')) WHERE pet_no IS NULL;

UPDATE live_pet SET gender = CASE gender WHEN '1' THEN '公' WHEN '2' THEN '母' ELSE gender END
WHERE gender IN ('1', '2');

UPDATE live_sale_order o
  JOIN live_pet p ON p.id = o.live_pet_id
  SET o.pet_no = p.pet_no
WHERE o.pet_no IS NULL;
