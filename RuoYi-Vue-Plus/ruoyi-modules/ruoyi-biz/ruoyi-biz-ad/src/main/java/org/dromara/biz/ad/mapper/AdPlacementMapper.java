package org.dromara.biz.ad.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.biz.ad.entity.AdPlacement;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface AdPlacementMapper extends BaseMapper<AdPlacement> {

    @Select("SELECT a.id AS id, a.title AS title, " +
            "a.image_url AS imageUrl, a.link_url AS linkUrl, a.description AS description, " +
            "pos.code AS positionCode, pos.name AS positionName " +
            "FROM ad_placement p " +
            "JOIN ad a ON a.id = p.ad_id " +
            "JOIN ad_position pos ON pos.id = p.position_id " +
            "WHERE p.status = 1 AND a.status = 1 AND pos.status = 1 " +
            "AND (p.store_id IS NULL OR p.store_id = #{storeId}) " +
            "AND (p.start_time IS NULL OR p.start_time <= NOW()) " +
            "AND (p.end_time IS NULL OR p.end_time >= NOW()) " +
            "AND (a.start_time IS NULL OR a.start_time <= NOW()) " +
            "AND (a.end_time IS NULL OR a.end_time >= NOW()) " +
            "ORDER BY p.sort_order ASC")
    List<Map<String, Object>> selectActiveByStore(@Param("storeId") Long storeId);
}
