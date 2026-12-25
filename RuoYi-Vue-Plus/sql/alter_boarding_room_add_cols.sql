ALTER TABLE boarding_room
  ADD COLUMN area decimal(10,2) DEFAULT NULL COMMENT '面积(㎡)' AFTER room_type,
  ADD COLUMN capacity int(11) DEFAULT 1 COMMENT '可容纳数量(只)' AFTER hourly_price,
  ADD COLUMN remark varchar(500) DEFAULT NULL COMMENT '备注' AFTER description;
