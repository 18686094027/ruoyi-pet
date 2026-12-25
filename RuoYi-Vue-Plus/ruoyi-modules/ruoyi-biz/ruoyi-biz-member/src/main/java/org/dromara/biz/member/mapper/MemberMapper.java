package org.dromara.biz.member.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.biz.member.entity.Member;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

@Mapper
public interface MemberMapper extends BaseMapper<Member> {

    @Update("UPDATE member SET balance = balance + #{delta}, " +
            "total_recharge = total_recharge + #{delta}, " +
            "total_gift = total_gift + #{gift}, " +
            "version = version + 1 " +
            "WHERE id = #{id} AND version = #{version}")
    int incrementBalance(@Param("id") Long id,
                         @Param("delta") BigDecimal delta,
                         @Param("gift") BigDecimal gift,
                         @Param("version") Integer version);

    @Update("UPDATE member SET balance = balance - #{amount}, " +
            "total_spent = total_spent + #{amount}, " +
            "order_count = IFNULL(order_count, 0) + 1, " +
            "last_order_time = NOW(), " +
            "version = version + 1 " +
            "WHERE id = #{id} AND version = #{version} AND balance >= #{amount}")
    int decrementBalance(@Param("id") Long id,
                         @Param("amount") BigDecimal amount,
                         @Param("version") Integer version);
}
