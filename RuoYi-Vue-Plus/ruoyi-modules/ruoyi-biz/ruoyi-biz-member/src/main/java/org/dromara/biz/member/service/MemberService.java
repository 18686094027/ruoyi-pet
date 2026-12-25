package org.dromara.biz.member.service;

import org.dromara.biz.common.base.BaseService;
import org.dromara.biz.member.entity.Member;
import org.dromara.biz.member.entity.MemberBalanceLog;
import org.dromara.biz.member.entity.MemberRechargeOrder;
import org.dromara.biz.member.entity.MemberStoreAccount;

import java.math.BigDecimal;

public interface MemberService extends BaseService<Member> {

    Member getByPhone(String phone);

    Member getByOpenid(String openid);

    void addPoints(Long memberId, Long storeId, Integer points, String reason);

    void deductPoints(Long memberId, Long storeId, Integer points, String reason);

    MemberStoreAccount getOrCreateAccount(Long memberId, Long storeId, Long tenantId);

    MemberStoreAccount getAccount(Long memberId, Long storeId);

    MemberRechargeOrder recharge(Long memberId, BigDecimal rechargeAmount, BigDecimal giftAmount,
                                  Integer source, Integer payType, Long storeId,
                                  Long operatorId, String operatorName, String remark);

    MemberBalanceLog deductBalance(Long memberId, BigDecimal amount, String orderNo,
                                    Integer source, Long storeId, Long operatorId,
                                    String operatorName, String remark);

    MemberBalanceLog addBalance(Long memberId, BigDecimal amount, Integer source, Integer payType,
                                 BigDecimal giftAmount, String orderNo, Long storeId,
                                 Long operatorId, String operatorName, String remark);

    String genRechargeOrderNo();

    java.util.List<MemberStoreAccount> listStoreAccounts(Long memberId);

    java.util.List<MemberStoreAccount> listStoreAccountsByMemberIds(java.util.List<Long> memberIds, Long storeId);

    void checkPhoneUnique(String phone, Long excludeId);
}
