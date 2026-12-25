package org.dromara.biz.member.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.member.entity.Member;
import org.dromara.biz.member.entity.MemberBalanceLog;
import org.dromara.biz.member.entity.MemberRechargeOrder;
import org.dromara.biz.member.entity.MemberStoreAccount;
import org.dromara.biz.member.mapper.MemberBalanceLogMapper;
import org.dromara.biz.member.mapper.MemberRechargeOrderMapper;
import org.dromara.biz.member.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "会员管理")
@RestController
@RequestMapping("/member")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;
    private final MemberBalanceLogMapper balanceLogMapper;
    private final MemberRechargeOrderMapper rechargeOrderMapper;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "分页查询会员")
    @SaCheckPermission("biz:member:query")
    @GetMapping("/page")
    public R<PageResult<Member>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long storeId) {

        Page<Member> page = pageQuery.build();
        LambdaQueryWrapper<Member> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Member::getNickname, keyword)
                    .or().like(Member::getPhone, keyword)
                    .or().like(Member::getRealName, keyword));
        }
        if (status != null) {
            wrapper.eq(Member::getStatus, status);
        }
        if (storeId != null) {
            wrapper.eq(Member::getStoreId, storeId);
        }
        applyMemberScope(wrapper);
        wrapper.orderByDesc(Member::getCreatedAt);

        Page<Member> result = memberService.page(page, wrapper);

        if (!result.getRecords().isEmpty()) {
            List<Member> records = result.getRecords();
            List<Long> memberIds = records.stream().map(Member::getId).collect(Collectors.toList());

            Long effectiveStoreId = storeId;
            if (effectiveStoreId == null && !deptStoreScope.hqLevel()) {
                effectiveStoreId = deptStoreScope.currentDeptId();
            }

            if (effectiveStoreId != null) {
                List<MemberStoreAccount> accounts = memberService.listStoreAccountsByMemberIds(memberIds, effectiveStoreId);
                Map<Long, MemberStoreAccount> accountMap = accounts.stream()
                        .collect(Collectors.toMap(MemberStoreAccount::getMemberId, a -> a, (a, b) -> a));
                for (Member m : records) {
                    MemberStoreAccount acc = accountMap.get(m.getId());
                    m.setBalance(acc != null && acc.getBalance() != null ? acc.getBalance() : BigDecimal.ZERO);
                    m.setPoints(acc != null && acc.getPoints() != null ? acc.getPoints() : 0);
                }
            } else {
                List<MemberStoreAccount> accounts = memberService.listStoreAccountsByMemberIds(memberIds, null);
                Map<Long, BigDecimal> sumMap = accounts.stream()
                        .collect(Collectors.groupingBy(MemberStoreAccount::getMemberId,
                                Collectors.reducing(BigDecimal.ZERO,
                                        a -> a.getBalance() == null ? BigDecimal.ZERO : a.getBalance(),
                                        BigDecimal::add)));
                for (Member m : records) {
                    m.setBalance(sumMap.getOrDefault(m.getId(), BigDecimal.ZERO));
                }
            }
        }

        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "会员详情")
    @SaCheckPermission("biz:member:query")
    @GetMapping("/{id}")
    public R<Member> getById(@PathVariable Long id,
                              @RequestParam(required = false) Long storeId) {
        Member member = memberService.getById(id);
        if (member == null) {
            return R.fail("会员不存在");
        }
        requireMemberVisible(member);
        Long effectiveStoreId = storeId;
        if (effectiveStoreId == null && !deptStoreScope.hqLevel()) {
            effectiveStoreId = deptStoreScope.currentDeptId();
        }
        if (effectiveStoreId != null) {
            MemberStoreAccount acc = memberService.getAccount(id, effectiveStoreId);
            member.setBalance(acc != null && acc.getBalance() != null ? acc.getBalance() : BigDecimal.ZERO);
            member.setPoints(acc != null && acc.getPoints() != null ? acc.getPoints() : 0);
        } else {
            List<MemberStoreAccount> accounts = memberService.listStoreAccounts(id);
            BigDecimal sum = accounts.stream()
                    .map(a -> a.getBalance() == null ? BigDecimal.ZERO : a.getBalance())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            member.setBalance(sum);
        }
        return R.ok(member);
    }

    @Operation(summary = "根据手机号查找会员")
    @SaCheckPermission("biz:member:query")
    @GetMapping("/by-phone")
    public R<Map<String, Object>> getByPhone(@RequestParam String phone) {
        Map<String, Object> result = new LinkedHashMap<>();
        Member member = memberService.getByPhone(phone);
        if (member == null) {
            result.put("exists", false);
            return R.ok(result);
        }
        boolean visible = memberVisible(member);
        result.put("exists", true);
        result.put("visible", visible);
        if (visible) {
            result.put("member", member);
        } else {
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("id", member.getId());
            info.put("phone", member.getPhone());
            info.put("nickname", member.getNickname());
            info.put("realName", member.getRealName());
            info.put("storeId", member.getStoreId());
            result.put("member", info);
        }
        return R.ok(result);
    }

    @Operation(summary = "会员列表（下拉选择）")
    @SaCheckPermission("biz:member:query")
    @GetMapping("/list")
    public R<List<Map<String, Object>>> list() {
        LambdaQueryWrapper<Member> wrapper = new LambdaQueryWrapper<Member>()
                .eq(Member::getStatus, 1).orderByDesc(Member::getCreatedAt).last("limit 500");
        applyMemberScope(wrapper);
        List<Member> members = memberService.list(wrapper);
        List<Map<String, Object>> options = members.stream().map(m -> {
            Map<String, Object> opt = new LinkedHashMap<>();
            opt.put("value", m.getId());
            String name = StringUtils.hasText(m.getNickname()) ? m.getNickname() : m.getRealName();
            String label = StringUtils.hasText(name) ? name : "";
            if (StringUtils.hasText(m.getPhone())) label += (label.isEmpty() ? "" : " ") + m.getPhone();
            opt.put("label", label.isEmpty() ? m.getId().toString() : label);
            opt.put("id", m.getId());
            opt.put("nickname", m.getNickname());
            opt.put("phone", m.getPhone());
            opt.put("realName", m.getRealName());
            return opt;
        }).collect(Collectors.toList());
        return R.ok(options);
    }

    @Operation(summary = "新增会员（手机号全局唯一，自动创建店铺账户）")
    @SaCheckPermission("biz:member:add")
    @PostMapping
    public R<Map<String, Object>> save(@RequestBody Member member,
                                        @RequestParam(required = false) Long storeId) {
        memberService.checkPhoneUnique(member.getPhone(), null);
        Long targetStoreId = member.getStoreId() != null ? member.getStoreId() : storeId;
        member.setStoreId(deptStoreScope.resolveStoreId(targetStoreId));
        memberService.save(member);

        Long sid = member.getStoreId() != null ? member.getStoreId() : (storeId != null ? storeId : 1L);
        MemberStoreAccount account = memberService.getOrCreateAccount(member.getId(), sid, member.getTenantId());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("memberId", member.getId());
        result.put("storeAccount", account);
        return R.ok(result);
    }

    @Operation(summary = "更新会员")
    @SaCheckPermission("biz:member:edit")
    @PutMapping
    public R<Void> update(@RequestBody Member member) {
        Member exists = memberService.getById(member.getId());
        if (exists == null) {
            return R.fail("会员不存在");
        }
        requireMemberVisible(exists);
        if (member.getStoreId() != null) {
            deptStoreScope.requireOwned(member.getStoreId(), "目标店铺");
        }
        memberService.checkPhoneUnique(member.getPhone(), member.getId());
        memberService.updateById(member);
        return R.ok();
    }

    @Operation(summary = "删除会员")
    @SaCheckPermission("biz:member:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        Member exists = memberService.getById(id);
        if (exists == null) {
            return R.fail("会员不存在");
        }
        requireMemberVisible(exists);
        memberService.removeById(id);
        return R.ok();
    }

    @Operation(summary = "将会员共享到指定店铺（创建店铺账户）")
    @SaCheckPermission("biz:member:add")
    @PostMapping("/{id}/share-to-store")
    public R<MemberStoreAccount> shareToStore(@PathVariable Long id,
                                               @RequestParam(required = false) Long storeId,
                                               @RequestParam(required = false) Long tenantId) {
        Member member = memberService.getById(id);
        if (member == null) return R.fail("会员不存在");
        Long targetStoreId = storeId != null ? storeId : deptStoreScope.currentDeptId();
        if (targetStoreId == null) {
            return R.fail("无法确定目标店铺，请重新登录或指定storeId");
        }
        deptStoreScope.requireOwned(targetStoreId, "目标店铺");
        MemberStoreAccount account = memberService.getOrCreateAccount(id, targetStoreId, tenantId);
        return R.ok(account);
    }

    @Operation(summary = "查询会员在各店铺的账户")
    @SaCheckPermission("biz:member:query")
    @GetMapping("/{id}/store-accounts")
    public R<List<MemberStoreAccount>> storeAccounts(@PathVariable Long id) {
        Member member = memberService.getById(id);
        if (member == null) return R.fail("会员不存在");
        requireMemberVisible(member);
        List<MemberStoreAccount> accounts = memberService.listStoreAccounts(id);
        return R.ok(accounts);
    }

    @Operation(summary = "收银台充值（完整流程）")
    @SaCheckPermission("biz:member:add")
    @PostMapping("/{id}/recharge")
    public R<MemberRechargeOrder> recharge(@PathVariable Long id,
                                            @RequestBody Map<String, Object> body) {
        BigDecimal rechargeAmount = new BigDecimal(body.getOrDefault("rechargeAmount", "0").toString());
        BigDecimal giftAmount = body.containsKey("giftAmount") && body.get("giftAmount") != null
                ? new BigDecimal(body.get("giftAmount").toString()) : BigDecimal.ZERO;
        Integer source = body.containsKey("source") ? Integer.valueOf(body.get("source").toString()) : 1;
        Integer payType = body.containsKey("payType") ? Integer.valueOf(body.get("payType").toString()) : 1;
        Long storeId = body.containsKey("storeId") && body.get("storeId") != null
                ? Long.valueOf(body.get("storeId").toString()) : null;

        Member member = memberService.getById(id);
        if (member == null) return R.fail("会员不存在");
        requireMemberVisible(member);
        if (storeId != null) {
            deptStoreScope.requireOwned(storeId, "目标店铺");
        }
        Long sid = storeId != null ? storeId : deptStoreScope.currentDeptId();
        if (sid == null) {
            sid = member.getStoreId() != null ? member.getStoreId() : 1L;
        }

        Long operatorId = body.containsKey("operatorId") && body.get("operatorId") != null
                ? Long.valueOf(body.get("operatorId").toString()) : null;
        String operatorName = body.containsKey("operatorName") && body.get("operatorName") != null
                ? body.get("operatorName").toString() : null;
        String remark = body.containsKey("remark") && body.get("remark") != null
                ? body.get("remark").toString() : null;

        MemberRechargeOrder order = memberService.recharge(id, rechargeAmount, giftAmount,
                source, payType, sid, operatorId, operatorName, remark);
        return R.ok(order);
    }

    @Operation(summary = "后台扣款（消费）")
    @SaCheckPermission("biz:member:add")
    @PostMapping("/{id}/deduct")
    public R<MemberBalanceLog> deduct(@PathVariable Long id,
                                       @RequestBody Map<String, Object> body) {
        BigDecimal deductAmount = new BigDecimal(body.getOrDefault("deductAmount", "0").toString());
        String orderNo = body.containsKey("orderNo") && body.get("orderNo") != null
                ? body.get("orderNo").toString() : null;
        Integer source = body.containsKey("source") ? Integer.valueOf(body.get("source").toString()) : 7;
        Long storeId = body.containsKey("storeId") && body.get("storeId") != null
                ? Long.valueOf(body.get("storeId").toString()) : null;

        Member member = memberService.getById(id);
        if (member == null) return R.fail("会员不存在");
        requireMemberVisible(member);
        if (storeId != null) {
            deptStoreScope.requireOwned(storeId, "目标店铺");
        }
        Long sid = storeId != null ? storeId : deptStoreScope.currentDeptId();
        if (sid == null) {
            sid = member.getStoreId() != null ? member.getStoreId() : 1L;
        }

        Long operatorId = body.containsKey("operatorId") && body.get("operatorId") != null
                ? Long.valueOf(body.get("operatorId").toString()) : null;
        String operatorName = body.containsKey("operatorName") && body.get("operatorName") != null
                ? body.get("operatorName").toString() : null;
        String remark = body.containsKey("remark") && body.get("remark") != null
                ? body.get("remark").toString() : null;

        MemberBalanceLog log = memberService.deductBalance(id, deductAmount, orderNo,
                source, sid, operatorId, operatorName, remark);
        return R.ok(log);
    }

    @Operation(summary = "充值订单列表")
    @SaCheckPermission("biz:member:query")
    @GetMapping("/recharge-orders")
    public R<PageResult<MemberRechargeOrder>> rechargeOrders(
            PageQuery pageQuery,
            @RequestParam(required = false) Long memberId,
            @RequestParam(required = false) Long storeId) {
        Page<MemberRechargeOrder> page = pageQuery.build();
        LambdaQueryWrapper<MemberRechargeOrder> wrapper = new LambdaQueryWrapper<>();
        if (memberId != null) wrapper.eq(MemberRechargeOrder::getMemberId, memberId);
        if (storeId != null) wrapper.eq(MemberRechargeOrder::getStoreId, storeId);
        deptStoreScope.applyScope(wrapper, MemberRechargeOrder::getStoreId);
        wrapper.orderByDesc(MemberRechargeOrder::getCreatedAt);

        Page<MemberRechargeOrder> result = rechargeOrderMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "会员余额流水")
    @SaCheckPermission("biz:member:query")
    @GetMapping("/{id}/balance-logs")
    public R<PageResult<MemberBalanceLog>> balanceLogs(
            @PathVariable Long id,
            PageQuery pageQuery,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Long storeId) {

        Member member = memberService.getById(id);
        if (member == null) return R.fail("会员不存在");
        requireMemberVisible(member);

        Page<MemberBalanceLog> page = pageQuery.build();
        LambdaQueryWrapper<MemberBalanceLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MemberBalanceLog::getMemberId, id);
        if (storeId != null) wrapper.eq(MemberBalanceLog::getStoreId, storeId);
        if (type != null) wrapper.eq(MemberBalanceLog::getType, type);
        deptStoreScope.applyScope(wrapper, MemberBalanceLog::getStoreId);
        wrapper.orderByDesc(MemberBalanceLog::getCreatedAt);

        Page<MemberBalanceLog> result = balanceLogMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    private void applyMemberScope(LambdaQueryWrapper<Member> wrapper) {
        List<Long> storeIds = deptStoreScope.visibleStoreIds();
        if (storeIds == null) {
            return;
        }
        if (storeIds.isEmpty()) {
            wrapper.apply("1 = 0");
            return;
        }
        String storeIdList = storeIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        wrapper.and(w -> w.in(Member::getStoreId, storeIds)
                .or().isNull(Member::getStoreId)
                .or().inSql(Member::getId,
                        "select member_id from member_store_account where store_id in (" + storeIdList + ")"));
    }

    private boolean memberVisible(Member member) {
        if (member == null) {
            return false;
        }
        if (deptStoreScope.covers(member.getStoreId())) {
            return true;
        }
        List<MemberStoreAccount> accounts = memberService.listStoreAccounts(member.getId());
        return accounts != null && accounts.stream().anyMatch(a -> deptStoreScope.covers(a.getStoreId()));
    }

    private void requireMemberVisible(Member member) {
        if (!memberVisible(member)) {
            throw new BusinessException("该会员不属于当前店铺管辖范围，无权操作");
        }
    }
}
