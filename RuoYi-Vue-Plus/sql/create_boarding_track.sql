CREATE TABLE IF NOT EXISTS boarding_track (
  id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '轨迹ID',
  tenant_id bigint(20) DEFAULT NULL COMMENT '租户ID',
  boarding_id bigint(20) NOT NULL COMMENT '寄养单ID',
  track_type tinyint(4) DEFAULT NULL COMMENT '轨迹类型:1-登记 2-入住 3-离店',
  track_time datetime DEFAULT NULL COMMENT '轨迹时间(登记/入住/离店时间)',
  operator_id bigint(20) DEFAULT NULL COMMENT '操作人ID',
  operator_name varchar(64) DEFAULT NULL COMMENT '操作人姓名',
  remark varchar(255) DEFAULT NULL COMMENT '备注',
  created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted tinyint(4) DEFAULT 0 COMMENT '删除标记',
  PRIMARY KEY (id),
  KEY idx_boarding_track_boarding (boarding_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='寄养轨迹表';

INSERT INTO boarding_track (tenant_id, boarding_id, track_type, track_time, operator_name, remark, created_at, updated_at)
SELECT tenant_id, id, 1, created_at, '系统', '历史数据回填', NOW(), NOW()
FROM boarding_order
WHERE deleted = 0
  AND id NOT IN (SELECT boarding_id FROM boarding_track WHERE track_type = 1 AND deleted = 0);

INSERT INTO boarding_track (tenant_id, boarding_id, track_type, track_time, operator_name, remark, created_at, updated_at)
SELECT tenant_id, id, 2, start_time, '系统', '历史数据回填', NOW(), NOW()
FROM boarding_order
WHERE deleted = 0
  AND start_time IS NOT NULL
  AND id NOT IN (SELECT boarding_id FROM boarding_track WHERE track_type = 2 AND deleted = 0);

INSERT INTO boarding_track (tenant_id, boarding_id, track_type, track_time, operator_id, operator_name, remark, created_at, updated_at)
SELECT tenant_id, id, 3, actual_end_time, operator_id, IFNULL(operator_name, '系统'), '历史数据回填', NOW(), NOW()
FROM boarding_order
WHERE deleted = 0
  AND actual_end_time IS NOT NULL
  AND id NOT IN (SELECT boarding_id FROM boarding_track WHERE track_type = 3 AND deleted = 0);
