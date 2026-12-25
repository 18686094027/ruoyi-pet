package org.dromara.biz.member.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.member.entity.Member;
import org.dromara.biz.member.entity.MemberBalanceLog;
import org.dromara.biz.member.entity.MemberRechargeOrder;
import org.dromara.biz.member.entity.MemberStoreAccount;
import org.dromara.biz.member.mapper.MemberBalanceLogMapper;
import org.dromara.biz.member.mapper.MemberMapper;
import org.dromara.biz.member.mapper.MemberRechargeOrderMapper;
import org.dromara.biz.member.mapper.MemberStoreAccountMapper;
import org.dromara.biz.member.service.MemberService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
public class MemberServiceImpl extends ServiceImpl<MemberMapper, Member> implements MemberService {

    private static final int MAX_RETRY = 3;
    private static final BigDecimal MAX_RECHARGE_AMOUNT = new BigDecimal("50000");
    private static final BigDecimal MAX_DEDUCT_AMOUNT = new BigDecimal("100000");
    private static final Long DEFAULT_STORE_ID = 1761000000000000101L;
    private static final Long DEFAULT_TENANT_ID = 1L;
    static final String CONFLICT_MARKER = "__OPTIMISTIC_CONFLICT__";

    private final MemberBalanceLogMapper balanceLogMapper;
    private final MemberRechargeOrderMapper rechargeOrderMapper;
    private final MemberStoreAccountMapper storeAccountMapper;
    private final TransactionTemplate txTemplate;

    public MemberServiceImpl(MemberBalanceLogMapper balanceLogMapper,
                             MemberRechargeOrderMapper rechargeOrderMapper,
                             MemberStoreAccountMapper storeAccountMapper,
                             PlatformTransactionManager transactionManager) {
        this.balanceLogMapper = balanceLogMapper;
        this.rechargeOrderMapper = rechargeOrderMapper;
        this.storeAccountMapper = storeAccountMapper;
        this.txTemplate = new TransactionTemplate(transactionManager);
        this.txTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public Member getByPhone(String phone) {
        return getOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getPhone, phone));
    }

    @Override
    public Member getByOpenid(String openid) {
        return getOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getOpenid, openid));
    }

    @Override
    public void checkPhoneUnique(String phone, Long excludeId) {
        if (phone == null || phone.isEmpty()) return;
        Member existing = getOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getPhone, phone));
        if (existing != null && !existing.getId().equals(excludeId)) {
            throw new RuntimeException("手机号 " + phone + " 已被会员 [" + existing.getId() + "] 使用，不能重复注册");
        }
    }

    @Override
    public MemberStoreAccount getAccount(Long memberId, Long storeId) {
        Long sid = storeId != null ? storeId : DEFAULT_STORE_ID;
        return storeAccountMapper.selectOne(new LambdaQueryWrapper<MemberStoreAccount>()
                .eq(MemberStoreAccount::getMemberId, memberId)
                .eq(MemberStoreAccount::getStoreId, sid));
    }

    @Override
    public MemberStoreAccount getOrCreateAccount(Long memberId, Long storeId, Long tenantId) {
        Long sid = storeId != null ? storeId : DEFAULT_STORE_ID;
        MemberStoreAccount account = getAccount(memberId, sid);
        if (account != null) return account;

        Member member = getById(memberId);
        Long tid = tenantId != null ? tenantId : (member != null ? member.getTenantId() : DEFAULT_TENANT_ID);

        storeAccountMapper.upsertAccount(memberId, sid, tid);
        account = getAccount(memberId, sid);
        if (account == null) {
            throw new BusinessException("会员账户创建失败(memberId=" + memberId + ", storeId=" + sid + ")");
        }
        return account;
    }

    @Override
    public void addPoints(Long memberId, Long storeId, Integer points, String reason) {
        if (points == null || points <= 0) {
            throw new BusinessException("增加积分必须为正整数");
        }
        Member member = getById(memberId);
        if (member == null) throw new BusinessException("会员不存在");

        MemberStoreAccount account = getOrCreateAccount(memberId, storeId, member.getTenantId());
        Integer version = account.getVersion() == null ? 0 : account.getVersion();
        int rows = storeAccountMapper.incrementPoints(memberId, storeId, points, version);
        if (rows == 0) {
            throw new BusinessException("积分增加失败，请刷新后重试");
        }
    }

    @Override
    public void deductPoints(Long memberId, Long storeId, Integer points, String reason) {
        if (points == null || points <= 0) {
            throw new BusinessException("扣减积分必须为正整数");
        }
        Member member = getById(memberId);
        if (member == null) throw new BusinessException("会员不存在");

        MemberStoreAccount account = getOrCreateAccount(memberId, storeId, member.getTenantId());
        Integer version = account.getVersion() == null ? 0 : account.getVersion();
        int rows = storeAccountMapper.decrementPoints(memberId, storeId, points, version);
        if (rows == 0) {
            MemberStoreAccount latest = getAccount(memberId, storeId);
            int remain = latest != null && latest.getPoints() != null ? latest.getPoints() : 0;
            if (remain < points) {
                throw new BusinessException("积分不足，当前 " + remain + " 分，无法扣减 " + points + " 分");
            }
            throw new BusinessException("积分扣减失败，请刷新后重试");
        }
    }

    @Override
    public String genRechargeOrderNo() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
        for (int attempt = 0; attempt < 5; attempt++) {
            String date = LocalDateTime.now().format(fmt);
            int rand = ThreadLocalRandom.current().nextInt(1_000_000);
            String no = "RC" + date + String.format("%06d", rand);
            Long cnt = rechargeOrderMapper.selectCount(new LambdaQueryWrapper<MemberRechargeOrder>()
                    .eq(MemberRechargeOrder::getOrderNo, no));
            if (cnt == null || cnt == 0) return no;
        }
        throw new RuntimeException("生成充值单号失败，请稍后重试");
    }

    @Override
    public MemberRechargeOrder recharge(Long memberId, BigDecimal rechargeAmount, BigDecimal giftAmount,
                                         Integer source, Integer payType, Long storeId,
                                         Long operatorId, String operatorName, String remark) {
        if (rechargeAmount == null || rechargeAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("充值金额必须大于 0");
        }
        if (rechargeAmount.compareTo(MAX_RECHARGE_AMOUNT) > 0) {
            throw new IllegalArgumentException("单次充值金额不能超过 50000");
        }
        if (giftAmount != null && giftAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("赠送金额不能为负数");
        }
        if (giftAmount != null && giftAmount.compareTo(MAX_RECHARGE_AMOUNT) > 0) {
            throw new IllegalArgumentException("赠送金额异常");
        }

        Member member = getById(memberId);
        if (member == null) throw new RuntimeException("会员不存在");

        final Long sid = storeId != null ? storeId : (member.getStoreId() != null ? member.getStoreId() : DEFAULT_STORE_ID);
        final Long tenantId = member.getTenantId();

        final BigDecimal finalRecharge = rechargeAmount == null ? BigDecimal.ZERO : rechargeAmount;
        final BigDecimal finalGift = giftAmount == null ? BigDecimal.ZERO : giftAmount;
        final BigDecimal balanceAmount = finalRecharge.add(finalGift);

        RuntimeException last = null;
        for (int i = 0; i < MAX_RETRY; i++) {
            try {
                return txTemplate.execute(status -> {
                    MemberRechargeOrder order = new MemberRechargeOrder();
                    order.setTenantId(tenantId);
                    order.setOrderNo(genRechargeOrderNo());
                    order.setMemberId(memberId);
                    order.setStoreId(sid);
                    order.setRechargeAmount(finalRecharge);
                    order.setGiftAmount(finalGift);
                    order.setBalanceAmount(balanceAmount);
                    order.setSource(source);
                    order.setPayType(payType);
                    order.setPayStatus(1);
                    order.setPayTime(LocalDateTime.now());
                    order.setOperatorId(operatorId);
                    order.setOperatorName(operatorName);
                    order.setRemark(remark);
                    rechargeOrderMapper.insert(order);

                    MemberBalanceLog logEntity = doAddOnce(memberId, sid, tenantId, balanceAmount,
                            source, payType, finalGift, order.getOrderNo(), operatorId, operatorName, remark);
                    return order;
                });
            } catch (BusinessException e) {
                if (CONFLICT_MARKER.equals(e.getMessage())) {
                    last = e;
                    log.warn("充值乐观锁冲突，重试 " + (i + 1) + "/" + MAX_RETRY);
                    sleepQuietly(i);
                    continue;
                }
                throw e;
            } catch (Exception e) {
                last = e instanceof RuntimeException ? (RuntimeException) e : new RuntimeException(e);
                log.warn("充值重试 " + (i + 1) + "/" + MAX_RETRY + ": " + e.getMessage());
                sleepQuietly(i);
            }
        }
        throw new BusinessException("充值繁忙，请稍后重试");
    }

    @Override
    public MemberBalanceLog addBalance(Long memberId, BigDecimal amount, Integer source, Integer payType,
                                         BigDecimal giftAmount, String orderNo, Long storeId,
                                         Long operatorId, String operatorName, String remark) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("金额必须大于 0");
        }
        RuntimeException last = null;
        for (int i = 0; i < MAX_RETRY; i++) {
            try {
                return txTemplate.execute(status -> {
                    Member member = getById(memberId);
                    if (member == null) throw new BusinessException("会员不存在");
                    Long sid = storeId != null ? storeId : DEFAULT_STORE_ID;
                    return doAddOnce(memberId, sid, member.getTenantId(), amount,
                            source, payType,
                            giftAmount == null ? BigDecimal.ZERO : giftAmount,
                            orderNo, operatorId, operatorName, remark);
                });
            } catch (BusinessException e) {
                if (CONFLICT_MARKER.equals(e.getMessage())) {
                    last = e;
                    log.warn("加余额乐观锁冲突，重试 " + (i + 1) + "/" + MAX_RETRY);
                    sleepQuietly(i);
                    continue;
                }
                throw e;
            } catch (Exception e) {
                last = e instanceof RuntimeException ? (RuntimeException) e : new RuntimeException(e);
                log.warn("加余额重试 " + (i + 1) + "/" + MAX_RETRY + ": " + e.getMessage());
                sleepQuietly(i);
            }
        }
        throw new BusinessException("操作繁忙，请稍后重试");
    }

    private MemberBalanceLog doAddOnce(Long memberId, Long storeId, Long tenantId, BigDecimal amount,
                                        Integer source, Integer payType, BigDecimal giftAmount,
                                        String orderNo, Long operatorId, String operatorName, String remark) {
        getOrCreateAccount(memberId, storeId, tenantId);
        MemberStoreAccount account = storeAccountMapper.selectOne(new LambdaQueryWrapper<MemberStoreAccount>()
                .eq(MemberStoreAccount::getMemberId, memberId)
                .eq(MemberStoreAccount::getStoreId, storeId));
        if (account == null) throw new BusinessException("会员账户不存在");

        Integer version = account.getVersion() == null ? 0 : account.getVersion();
        int rows = storeAccountMapper.incrementBalance(memberId, storeId, amount, giftAmount, version);
        if (rows == 0) {
            throw new BusinessException(CONFLICT_MARKER);
        }

        MemberStoreAccount updated = storeAccountMapper.selectOne(new LambdaQueryWrapper<MemberStoreAccount>()
                .eq(MemberStoreAccount::getMemberId, memberId)
                .eq(MemberStoreAccount::getStoreId, storeId));
        BigDecimal newBalance = updated != null && updated.getBalance() != null
                ? updated.getBalance() : account.getBalance().add(amount);

        MemberBalanceLog logEntity = new MemberBalanceLog();
        logEntity.setTenantId(tenantId);
        logEntity.setMemberId(memberId);
        logEntity.setAmount(amount);
        logEntity.setBalance(newBalance);
        logEntity.setType(1);
        logEntity.setSource(source);
        logEntity.setPayType(payType);
        logEntity.setGiftAmount(giftAmount);
        logEntity.setOrderNo(orderNo);
        logEntity.setStoreId(storeId);
        logEntity.setOperatorId(operatorId);
        logEntity.setOperatorName(operatorName);
        logEntity.setRemark(remark);
        balanceLogMapper.insert(logEntity);
        return logEntity;
    }

    @Override
    public MemberBalanceLog deductBalance(Long memberId, BigDecimal amount, String orderNo,
                                           Integer source, Long storeId, Long operatorId,
                                           String operatorName, String remark) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("扣款金额必须大于 0");
        }
        if (amount.compareTo(MAX_DEDUCT_AMOUNT) > 0) {
            throw new IllegalArgumentException("单次扣款金额不能超过 100000");
        }

        Member member = getById(memberId);
        if (member == null) throw new RuntimeException("会员不存在");
        Long sid = storeId != null ? storeId : (member.getStoreId() != null ? member.getStoreId() : DEFAULT_STORE_ID);
        final Long tenantId = member.getTenantId();

        RuntimeException last = null;
        for (int i = 0; i < MAX_RETRY; i++) {
            try {
                return txTemplate.execute(status -> doDeductOnce(memberId, sid, tenantId, amount,
                        orderNo, source, operatorId, operatorName, remark));
            } catch (BusinessException e) {
                if (CONFLICT_MARKER.equals(e.getMessage())) {
                    last = e;
                    log.warn("扣款乐观锁冲突，重试 " + (i + 1) + "/" + MAX_RETRY);
                    sleepQuietly(i);
                    continue;
                }
                throw e;
            } catch (Exception e) {
                last = e instanceof RuntimeException ? (RuntimeException) e : new RuntimeException(e);
                log.warn("扣款重试 " + (i + 1) + "/" + MAX_RETRY + ": " + e.getMessage());
                sleepQuietly(i);
            }
        }
        throw new BusinessException("扣款繁忙，请稍后重试");
    }

    private MemberBalanceLog doDeductOnce(Long memberId, Long storeId, Long tenantId, BigDecimal amount,
                                           String orderNo, Integer source, Long operatorId,
                                           String operatorName, String remark) {
        MemberStoreAccount account = storeAccountMapper.selectOne(new LambdaQueryWrapper<MemberStoreAccount>()
                .eq(MemberStoreAccount::getMemberId, memberId)
                .eq(MemberStoreAccount::getStoreId, storeId));
        if (account == null) {
            throw new BusinessException("该店铺下会员无账户，请先充值");
        }

        Integer version = account.getVersion() == null ? 0 : account.getVersion();
        int rows = storeAccountMapper.decrementBalance(memberId, storeId, amount, version);
        if (rows == 0) {
            MemberStoreAccount latest = storeAccountMapper.selectOne(new LambdaQueryWrapper<MemberStoreAccount>()
                    .eq(MemberStoreAccount::getMemberId, memberId)
                    .eq(MemberStoreAccount::getStoreId, storeId));
            BigDecimal latestBal = latest != null && latest.getBalance() != null
                    ? latest.getBalance() : BigDecimal.ZERO;
            if (latestBal.compareTo(amount) < 0) {
                throw new BusinessException("店铺余额不足，当前余额 " + latestBal.toPlainString());
            }
            throw new BusinessException(CONFLICT_MARKER);
        }

        MemberStoreAccount updated = storeAccountMapper.selectOne(new LambdaQueryWrapper<MemberStoreAccount>()
                .eq(MemberStoreAccount::getMemberId, memberId)
                .eq(MemberStoreAccount::getStoreId, storeId));
        BigDecimal newBalance = updated != null && updated.getBalance() != null
                ? updated.getBalance() : account.getBalance().subtract(amount);

        MemberBalanceLog logEntity = new MemberBalanceLog();
        logEntity.setTenantId(tenantId);
        logEntity.setMemberId(memberId);
        logEntity.setAmount(amount.negate());
        logEntity.setBalance(newBalance);
        logEntity.setType(2);
        logEntity.setSource(source == null ? 7 : source);
        logEntity.setPayType(5);
        logEntity.setGiftAmount(BigDecimal.ZERO);
        logEntity.setOrderNo(orderNo);
        logEntity.setStoreId(storeId);
        logEntity.setOperatorId(operatorId);
        logEntity.setOperatorName(operatorName);
        logEntity.setRemark(remark);
        balanceLogMapper.insert(logEntity);
        return logEntity;
    }


    @Override
    public List<MemberStoreAccount> listStoreAccounts(Long memberId) {
        return storeAccountMapper.selectList(new LambdaQueryWrapper<MemberStoreAccount>()
                .eq(MemberStoreAccount::getMemberId, memberId));
    }

    @Override
    public List<MemberStoreAccount> listStoreAccountsByMemberIds(List<Long> memberIds, Long storeId) {
        if (memberIds == null || memberIds.isEmpty()) {
            if (storeId == null) {
                return java.util.Collections.emptyList();
            }
            return storeAccountMapper.selectList(new LambdaQueryWrapper<MemberStoreAccount>()
                    .eq(MemberStoreAccount::getStoreId, storeId));
        }
        return storeAccountMapper.selectList(new LambdaQueryWrapper<MemberStoreAccount>()
                .in(MemberStoreAccount::getMemberId, memberIds)
                .eq(storeId != null, MemberStoreAccount::getStoreId, storeId));
    }
    private void sleepQuietly(int attempt) {
        try {
            Thread.sleep(20L * (attempt + 1));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
