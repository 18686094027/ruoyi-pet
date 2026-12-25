package org.dromara.biz.member.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.dromara.biz.member.entity.MemberStoreAccount;

import java.math.BigDecimal;

@Mapper
public interface MemberStoreAccountMapper extends BaseMapper<MemberStoreAccount> {

    @Update("INSERT INTO member_store_account (member_id, store_id, tenant_id, balance, total_recharge, total_gift, total_spent, order_count, points, version) " +
            "VALUES (#{memberId}, #{storeId}, #{tenantId}, 0, 0, 0, 0, 0, 0, 0) " +
            "ON DUPLICATE KEY UPDATE member_id = member_id")
    int upsertAccount(@Param("memberId") Long memberId,
                      @Param("storeId") Long storeId,
                      @Param("tenantId") Long tenantId);

    @Update("UPDATE member_store_account SET balance = balance + #{delta}, " +
            "total_recharge = total_recharge + #{delta}, " +
            "total_gift = total_gift + #{gift}, " +
            "version = version + 1 " +
            "WHERE member_id = #{memberId} AND store_id = #{storeId} AND version = #{version}")
    int incrementBalance(@Param("memberId") Long memberId,
                         @Param("storeId") Long storeId,
                         @Param("delta") BigDecimal delta,
                         @Param("gift") BigDecimal gift,
                         @Param("version") Integer version);

    @Update("UPDATE member_store_account SET balance = balance - #{amount}, " +
            "total_spent = total_spent + #{amount}, " +
            "order_count = order_count + 1, " +
            "last_order_time = NOW(), " +
            "version = version + 1 " +
            "WHERE member_id = #{memberId} AND store_id = #{storeId} " +
            "AND version = #{version} AND balance >= #{amount}")
    int decrementBalance(@Param("memberId") Long memberId,
                         @Param("storeId") Long storeId,
                         @Param("amount") BigDecimal amount,
                         @Param("version") Integer version);

    @Update("UPDATE member_store_account SET points = points + #{delta}, version = version + 1 " +
            "WHERE member_id = #{memberId} AND store_id = #{storeId} AND version = #{version}")
    int incrementPoints(@Param("memberId") Long memberId,
                        @Param("storeId") Long storeId,
                        @Param("delta") Integer delta,
                        @Param("version") Integer version);

    @Update("UPDATE member_store_account SET points = points - #{delta}, version = version + 1 " +
            "WHERE member_id = #{memberId} AND store_id = #{storeId} " +
            "AND version = #{version} AND points >= #{delta}")
    int decrementPoints(@Param("memberId") Long memberId,
                        @Param("storeId") Long storeId,
                        @Param("delta") Integer delta,
                        @Param("version") Integer version);
}
