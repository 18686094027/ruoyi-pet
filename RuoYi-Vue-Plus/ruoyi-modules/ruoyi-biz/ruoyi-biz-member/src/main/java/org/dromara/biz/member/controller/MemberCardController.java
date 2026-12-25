package org.dromara.biz.member.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.member.entity.MemberCard;
import org.dromara.biz.member.entity.MemberCardPackage;
import org.dromara.biz.member.entity.MemberCardUseLog;
import org.dromara.biz.member.mapper.MemberCardMapper;
import org.dromara.biz.member.mapper.MemberCardPackageMapper;
import org.dromara.biz.member.mapper.MemberCardUseLogMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "次卡/疗程卡管理")
@RestController
@RequestMapping("/member-card")
@RequiredArgsConstructor
public class MemberCardController {

    private final MemberCardPackageMapper cardPackageMapper;
    private final MemberCardMapper memberCardMapper;
    private final MemberCardUseLogMapper useLogMapper;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "次卡套餐分页")
    @SaCheckPermission("biz:member-card:query")
    @GetMapping("/package/page")
    public R<PageResult<MemberCardPackage>> packagePage(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer cardType) {

        Page<MemberCardPackage> page = pageQuery.build();
        LambdaQueryWrapper<MemberCardPackage> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.like(MemberCardPackage::getCardName, keyword);
        if (cardType != null) wrapper.eq(MemberCardPackage::getCardType, cardType);
        deptStoreScope.applyScope(wrapper, MemberCardPackage::getStoreId);
        wrapper.orderByDesc(MemberCardPackage::getCreatedAt);

        Page<MemberCardPackage> result = cardPackageMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "次卡套餐列表(销售)")
    @SaCheckPermission("biz:member-card:query")
    @GetMapping("/package/list")
    public R<List<MemberCardPackage>> packageList() {
        LambdaQueryWrapper<MemberCardPackage> wrapper = new LambdaQueryWrapper<MemberCardPackage>()
                .eq(MemberCardPackage::getStatus, 1).orderByDesc(MemberCardPackage::getCreatedAt);
        deptStoreScope.applyScope(wrapper, MemberCardPackage::getStoreId);
        return R.ok(cardPackageMapper.selectList(wrapper));
    }

    @Operation(summary = "新增套餐")
    @SaCheckPermission("biz:member-card:add")
    @PostMapping("/package")
    public R<Void> savePackage(@RequestBody MemberCardPackage pkg) {
        if (pkg.getStatus() == null) pkg.setStatus(1);
        pkg.setStoreId(deptStoreScope.resolveStoreId(pkg.getStoreId()));
        cardPackageMapper.insert(pkg);
        return R.ok();
    }

    @Operation(summary = "更新套餐")
    @SaCheckPermission("biz:member-card:edit")
    @PutMapping("/package")
    public R<Void> updatePackage(@RequestBody MemberCardPackage pkg) {
        MemberCardPackage exists = cardPackageMapper.selectById(pkg.getId());
        if (exists == null) throw new BusinessException("套餐不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该套餐");
        if (pkg.getStoreId() != null) deptStoreScope.requireOwned(pkg.getStoreId(), "目标店铺");
        cardPackageMapper.updateById(pkg);
        return R.ok();
    }

    @Operation(summary = "删除套餐")
    @SaCheckPermission("biz:member-card:remove")
    @DeleteMapping("/package/{id}")
    public R<Void> deletePackage(@PathVariable Long id) {
        MemberCardPackage exists = cardPackageMapper.selectById(id);
        if (exists == null) throw new BusinessException("套餐不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该套餐");
        cardPackageMapper.deleteById(id);
        return R.ok();
    }

    @Operation(summary = "会员购买次卡")
    @SaCheckPermission("biz:member-card:add")
    @PostMapping("/purchase")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> purchase(@RequestBody MemberCard memberCard) {
        if (memberCard.getCardPackageId() == null) {
            throw new BusinessException("购卡必须指定有效套餐");
        }
        MemberCardPackage pkg = cardPackageMapper.selectById(memberCard.getCardPackageId());
        if (pkg == null) {
            throw new BusinessException("套餐不存在(id=" + memberCard.getCardPackageId() + ")");
        }
        if (pkg.getStatus() == null || pkg.getStatus() != 1) {
            throw new BusinessException("套餐已下架,不能购买");
        }
        deptStoreScope.requireOwned(pkg.getStoreId(), "该套餐");

        memberCard.setCardName(pkg.getCardName());
        memberCard.setCardType(pkg.getCardType());
        memberCard.setTotalTimes(pkg.getTotalTimes());
        memberCard.setRemainTimes(pkg.getTotalTimes());
        memberCard.setPurchasePrice(pkg.getSalePrice());
        if (memberCard.getExpireDate() == null && pkg.getValidDays() != null) {
            memberCard.setExpireDate(LocalDate.now().plusDays(pkg.getValidDays()));
        }
        memberCard.setUsedTimes(0);
        memberCard.setPurchaseTime(LocalDateTime.now());
        memberCard.setStatus(1);
        memberCard.setStoreId(deptStoreScope.resolveStoreId(pkg.getStoreId()));
        memberCardMapper.insert(memberCard);
        return R.ok();
    }

    @Operation(summary = "会员次卡列表")
    @SaCheckPermission("biz:member-card:query")
    @GetMapping("/member/list")
    public R<List<MemberCard>> memberCards(@RequestParam Long memberId, @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<MemberCard> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MemberCard::getMemberId, memberId);
        if (status != null) wrapper.eq(MemberCard::getStatus, status);
        deptStoreScope.applyScope(wrapper, MemberCard::getStoreId);
        wrapper.orderByDesc(MemberCard::getExpireDate);
        return R.ok(memberCardMapper.selectList(wrapper));
    }

    @Operation(summary = "次卡详情")
    @SaCheckPermission("biz:member-card:query")
    @GetMapping("/{id}")
    public R<MemberCard> getById(@PathVariable Long id) {
        MemberCard card = memberCardMapper.selectById(id);
        if (card != null) deptStoreScope.requireCovered(card.getStoreId(), "该次卡");
        return R.ok(card);
    }

    @Operation(summary = "次卡核销(使用次数)")
    @SaCheckPermission("biz:member-card:add")
    @PostMapping("/{id}/use")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> useCard(@PathVariable Long id, @RequestBody MemberCardUseLog log) {
        MemberCard card = memberCardMapper.selectById(id);
        if (card == null) throw new BusinessException("次卡不存在");
        deptStoreScope.requireOwned(card.getStoreId(), "该次卡");
        if (card.getStatus() == null || card.getStatus() != 1) throw new BusinessException("次卡状态异常");
        if (card.getExpireDate() != null && card.getExpireDate().isBefore(LocalDate.now())) {
            throw new BusinessException("次卡已过期");
        }

        int used = log.getUsedTimes() != null ? log.getUsedTimes() : 1;
        if (used <= 0) throw new BusinessException("核销次数必须大于0");
        int remain = card.getRemainTimes() == null ? 0 : card.getRemainTimes();
        if (used > remain) throw new BusinessException("核销次数超过剩余次数");

        int newRemain = remain - used;
        int newUsed = (card.getUsedTimes() == null ? 0 : card.getUsedTimes()) + used;
        int newStatus = newRemain == 0 ? 2 : 1;

        int affected = memberCardMapper.update(null,
            new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<MemberCard>()
                .eq(MemberCard::getId, id)
                .eq(MemberCard::getStatus, 1)
                .ge(MemberCard::getRemainTimes, used)
                .set(MemberCard::getUsedTimes, newUsed)
                .set(MemberCard::getRemainTimes, newRemain)
                .set(MemberCard::getStatus, newStatus)
        );
        if (affected == 0) throw new BusinessException("核销失败，次卡状态已变更或剩余次数不足，请刷新后重试");

        log.setCardId(id);
        log.setMemberId(card.getMemberId());
        log.setUsedTimes(used);
        log.setUseTime(LocalDateTime.now());
        log.setStoreId(deptStoreScope.resolveStoreId(card.getStoreId()));
        useLogMapper.insert(log);
        return R.ok();
    }

    @Operation(summary = "次卡使用记录")
    @SaCheckPermission("biz:member-card:query")
    @GetMapping("/{id}/use-logs")
    public R<List<MemberCardUseLog>> useLogs(@PathVariable Long id) {
        MemberCard card = memberCardMapper.selectById(id);
        if (card != null) deptStoreScope.requireCovered(card.getStoreId(), "该次卡");
        LambdaQueryWrapper<MemberCardUseLog> wrapper = new LambdaQueryWrapper<MemberCardUseLog>()
                .eq(MemberCardUseLog::getCardId, id).orderByDesc(MemberCardUseLog::getUseTime);
        deptStoreScope.applyScope(wrapper, MemberCardUseLog::getStoreId);
        return R.ok(useLogMapper.selectList(wrapper));
    }

    @Operation(summary = "次卡剩余次数调整")
    @SaCheckPermission("biz:member-card:edit")
    @PostMapping("/{id}/adjust")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> adjust(@PathVariable Long id, @RequestParam Integer remainTimes, @RequestParam(required = false) String remark) {
        if (remainTimes == null || remainTimes < 0) throw new BusinessException("剩余次数不能为负");

        MemberCard card = memberCardMapper.selectById(id);
        if (card == null) throw new BusinessException("次卡不存在");
        deptStoreScope.requireOwned(card.getStoreId(), "该次卡");
        if (card.getStatus() == null || card.getStatus() != 1) throw new BusinessException("次卡状态异常");
        int total = card.getTotalTimes() == null ? 0 : card.getTotalTimes();
        int used = card.getUsedTimes() == null ? 0 : card.getUsedTimes();
        if (remainTimes + used > total) {
            throw new BusinessException("剩余次数不能超过总次数");
        }

        int oldRemain = card.getRemainTimes() == null ? 0 : card.getRemainTimes();
        int affected = memberCardMapper.update(null,
            new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<MemberCard>()
                .eq(MemberCard::getId, id)
                .eq(MemberCard::getStatus, 1)
                .set(MemberCard::getRemainTimes, remainTimes)
                .set(MemberCard::getStatus, remainTimes == 0 ? 2 : 1)
        );
        if (affected == 0) throw new BusinessException("调整失败，次卡状态已变更");

        MemberCardUseLog audit = new MemberCardUseLog();
        audit.setCardId(id);
        audit.setMemberId(card.getMemberId());
        audit.setUsedTimes(0);
        audit.setUseTime(LocalDateTime.now());
        audit.setRemark("调整剩余次数: " + oldRemain + " → " + remainTimes + (remark != null ? " | " + remark : ""));
        audit.setStoreId(deptStoreScope.resolveStoreId(card.getStoreId()));
        useLogMapper.insert(audit);

        return R.ok();
    }

    @Operation(summary = "会员卡-分页查询")
    @SaCheckPermission("biz:member-card:query")
    @GetMapping("/page")
    public R<PageResult<MemberCard>> cardPage(
            PageQuery pageQuery,
            @RequestParam(required = false) Long memberId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {

        Page<MemberCard> page = pageQuery.build();
        LambdaQueryWrapper<MemberCard> wrapper = new LambdaQueryWrapper<>();
        if (memberId != null) wrapper.eq(MemberCard::getMemberId, memberId);
        if (StringUtils.hasText(keyword)) wrapper.like(MemberCard::getCardName, keyword);
        if (status != null) wrapper.eq(MemberCard::getStatus, status);
        deptStoreScope.applyScope(wrapper, MemberCard::getStoreId);
        wrapper.orderByDesc(MemberCard::getPurchaseTime);

        Page<MemberCard> result = memberCardMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "会员购卡(buy别名)")
    @SaCheckPermission("biz:member-card:add")
    @PostMapping("/buy")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> buy(@RequestBody MemberCard memberCard) {
        return purchase(memberCard);
    }

    @Operation(summary = "会员购卡(根路径别名)")
    @SaCheckPermission("biz:member-card:add")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Void> save(@RequestBody MemberCard memberCard) {
        return purchase(memberCard);
    }

    @Operation(summary = "次卡使用记录-分页")
    @SaCheckPermission("biz:member-card:query")
    @GetMapping("/use-log")
    public R<PageResult<MemberCardUseLog>> useLogPage(
            PageQuery pageQuery,
            @RequestParam(required = false) Long cardId,
            @RequestParam(required = false) Long memberId) {

        Page<MemberCardUseLog> page = pageQuery.build();
        LambdaQueryWrapper<MemberCardUseLog> wrapper = new LambdaQueryWrapper<>();
        if (cardId != null) wrapper.eq(MemberCardUseLog::getCardId, cardId);
        if (memberId != null) wrapper.eq(MemberCardUseLog::getMemberId, memberId);
        deptStoreScope.applyScope(wrapper, MemberCardUseLog::getStoreId);
        wrapper.orderByDesc(MemberCardUseLog::getUseTime);

        Page<MemberCardUseLog> result = useLogMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }
}
