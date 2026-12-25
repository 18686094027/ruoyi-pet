package org.dromara.biz.ad.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ad_placement")
public class AdPlacement {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long adId;

    private Long positionId;

    private Long storeId;

    private Integer sortOrder;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
