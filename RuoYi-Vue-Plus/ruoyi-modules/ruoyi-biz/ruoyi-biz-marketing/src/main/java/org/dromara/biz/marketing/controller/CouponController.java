package org.dromara.biz.marketing.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.marketing.entity.Coupon;
import org.dromara.biz.marketing.entity.MemberCoupon;
import org.dromara.biz.marketing.mapper.CouponMapper;
import org.dromara.biz.marketing.mapper.MemberCouponMapper;
import org.dromara.biz.member.mapper.MemberMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "优惠券管理")
@RestController
@RequestMapping("/marketing/coupon")
@RequiredArgsConstructor
public class CouponController {

    private final CouponMapper couponMapper;
    private final MemberCouponMapper memberCouponMapper;
    private final MemberMapper memberMapper;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "分页查询优惠券")
    @SaCheckPermission("biz:marketing:coupon:query")
    @GetMapping("/page")
    public R<PageResult<Coupon>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer couponType,
            @RequestParam(required = false) Integer status) {

        Page<Coupon> page = pageQuery.build();
        LambdaQueryWrapper<Coupon> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.like(Coupon::getCouponName, keyword);
        if (couponType != null) wrapper.eq(Coupon::getCouponType, couponType);
        if (status != null) wrapper.eq(Coupon::getStatus, status);
        deptStoreScope.applyScope(wrapper, Coupon::getStoreId);
        wrapper.orderByDesc(Coupon::getCreatedAt);

        Page<Coupon> result = couponMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "详情")
    @SaCheckPermission("biz:marketing:coupon:query")
    @GetMapping("/{id}")
    public R<Coupon> getById(@PathVariable Long id) {
        Coupon coupon = couponMapper.selectById(id);
        if (coupon != null) deptStoreScope.requireCovered(coupon.getStoreId(), "该优惠券");
        return R.ok(coupon);
    }

    @Operation(summary = "新增")
    @SaCheckPermission("biz:marketing:coupon:add")
    @PostMapping
    public R<Void> save(@RequestBody Coupon coupon) {
        if (coupon.getStatus() == null) coupon.setStatus(1);
        if (!StringUtils.hasText(coupon.getCouponCode())) coupon.setCouponCode("CP" + System.currentTimeMillis());
        coupon.setStoreId(deptStoreScope.resolveStoreId(coupon.getStoreId()));
        couponMapper.insert(coupon);
        return R.ok();
    }

    @Operation(summary = "更新")
    @SaCheckPermission("biz:marketing:coupon:edit")
    @PutMapping
    public R<Void> update(@RequestBody Coupon coupon) {
        Coupon exists = couponMapper.selectById(coupon.getId());
        if (exists == null) return R.fail("优惠券不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该优惠券");
        if (coupon.getStoreId() != null) deptStoreScope.requireOwned(coupon.getStoreId(), "目标店铺");
        couponMapper.updateById(coupon);
        return R.ok();
    }

    @Operation(summary = "删除")
    @SaCheckPermission("biz:marketing:coupon:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        Coupon exists = couponMapper.selectById(id);
        if (exists == null) return R.fail("优惠券不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该优惠券");
        couponMapper.deleteById(id);
        return R.ok();
    }

    @Operation(summary = "批量发放优惠券")
    @SaCheckPermission("biz:marketing:coupon:add")
    @PostMapping("/issue")
    @Transactional(rollbackFor = Exception.class)
    public R<Integer> issue(@RequestBody Map<String, Object> body) {
        Long couponId = Long.valueOf(body.get("couponId").toString());
        @SuppressWarnings("unchecked")
        List<Integer> memberIdList = (List<Integer>) body.get("memberIds");

        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null) return R.fail("优惠券不存在");
        deptStoreScope.requireOwned(coupon.getStoreId(), "该优惠券");
        if (coupon.getStatus() != 1) return R.fail("优惠券已下架");

        int count = 0;
        for (Integer mid : memberIdList) {
            MemberCoupon mc = new MemberCoupon();
            mc.setCouponId(couponId);
            mc.setStoreId(coupon.getStoreId());
            mc.setCouponName(coupon.getCouponName());
            mc.setCouponType(coupon.getCouponType());
            mc.setAmount(coupon.getAmount());
            mc.setMinAmount(coupon.getMinAmount());
            mc.setMemberId(Long.valueOf(mid));
            mc.setReceiveTime(LocalDateTime.now());
            mc.setExpireTime(coupon.getEndTime());
            mc.setStatus(0);
            memberCouponMapper.insert(mc);
            count++;
        }
        coupon.setReceivedCount((coupon.getReceivedCount() == null ? 0 : coupon.getReceivedCount()) + count);
        couponMapper.updateById(coupon);
        return R.ok(count);
    }

    @Operation(summary = "会员领取优惠券")
    @SaCheckPermission("biz:marketing:coupon:add")
    @PostMapping("/receive/{couponId}")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> receive(@PathVariable Long couponId, @RequestParam(required = false) Long memberId) {
        if (memberId == null || memberId <= 0) throw new BusinessException("请选择会员");
        if (memberMapper.selectById(memberId) == null) throw new BusinessException("会员不存在");

        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null) throw new BusinessException("优惠券不存在");
        deptStoreScope.requireOwned(coupon.getStoreId(), "该优惠券");
        if (coupon.getStatus() == null || coupon.getStatus() != 1) throw new BusinessException("优惠券已下架");
        if (coupon.getTotalCount() == null || coupon.getTotalCount() <= 0) throw new BusinessException("优惠券发行量配置异常");

        Long existCount = memberCouponMapper.selectCount(
                new LambdaQueryWrapper<MemberCoupon>()
                        .eq(MemberCoupon::getMemberId, memberId)
                        .eq(MemberCoupon::getCouponId, couponId));
        if (existCount != null && existCount > 0) throw new BusinessException("您已领取过该优惠券");

        int rows = couponMapper.update(null,
                Wrappers.<Coupon>lambdaUpdate()
                        .eq(Coupon::getId, couponId)
                        .apply("received_count < total_count")
                        .setSql("received_count = received_count + 1"));
        if (rows == 0) throw new BusinessException("优惠券已领完");

        MemberCoupon mc = new MemberCoupon();
        mc.setCouponId(couponId);
        mc.setStoreId(deptStoreScope.resolveStoreId(coupon.getStoreId()));
        mc.setCouponName(coupon.getCouponName());
        mc.setCouponType(coupon.getCouponType());
        mc.setAmount(coupon.getAmount());
        mc.setMinAmount(coupon.getMinAmount());
        mc.setMemberId(memberId);
        mc.setReceiveTime(LocalDateTime.now());
        mc.setExpireTime(coupon.getEndTime());
        mc.setStatus(0);
        try {
            memberCouponMapper.insert(mc);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            throw new BusinessException("您已领取过该优惠券");
        }
        return R.ok();
    }

    @Operation(summary = "核销优惠券(用券)")
    @SaCheckPermission("biz:marketing:coupon:add")
    @PostMapping("/redeem/{id}")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> redeem(@PathVariable Long id, @RequestParam(required = false) Long orderId) {
        MemberCoupon mc = memberCouponMapper.selectById(id);
        if (mc == null) return R.fail("优惠券不存在");
        if (mc.getStatus() != 0) return R.fail("优惠券已使用或已过期");
        mc.setStatus(1);
        if (orderId != null) mc.setUseOrderId(orderId);
        mc.setUseTime(LocalDateTime.now());
        memberCouponMapper.updateById(mc);

        Coupon coupon = couponMapper.selectById(mc.getCouponId());
        if (coupon != null) {
            coupon.setUsedCount(coupon.getUsedCount() == null ? 1 : coupon.getUsedCount() + 1);
            couponMapper.updateById(coupon);
        }
        return R.ok();
    }

    @Operation(summary = "会员券包列表")
    @SaCheckPermission("biz:marketing:coupon:query")
    @GetMapping("/member/list")
    public R<List<MemberCoupon>> memberList(@RequestParam Long memberId, @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<MemberCoupon> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MemberCoupon::getMemberId, memberId);
        if (status != null) wrapper.eq(MemberCoupon::getStatus, status);
        wrapper.orderByAsc(MemberCoupon::getExpireTime);
        return R.ok(memberCouponMapper.selectList(wrapper));
    }

    @Operation(summary = "可用优惠券(结算时查询)")
    @SaCheckPermission("biz:marketing:coupon:query")
    @GetMapping("/available")
    public R<List<MemberCoupon>> available(
            @RequestParam Long memberId,
            @RequestParam(required = false) java.math.BigDecimal orderAmount) {

        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<MemberCoupon> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MemberCoupon::getMemberId, memberId);
        wrapper.eq(MemberCoupon::getStatus, 0);
        wrapper.gt(MemberCoupon::getExpireTime, now);
        wrapper.orderByDesc(MemberCoupon::getAmount);

        List<MemberCoupon> list = memberCouponMapper.selectList(wrapper);
        if (orderAmount != null) {
            list = list.stream().filter(c -> c.getMinAmount() == null || c.getMinAmount().compareTo(orderAmount) <= 0)
                    .collect(java.util.stream.Collectors.toList());
        }
        return R.ok(list);
    }
}
