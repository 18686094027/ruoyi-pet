package org.dromara.biz.common.controller;

import org.dromara.biz.common.result.R;
import org.dromara.biz.common.utils.CodeGenerator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Tag(name = "通用接口")
@RestController
@RequestMapping("/common")
public class CommonController {

    private static final Map<String, java.util.function.Supplier<String>> GENERATORS = new HashMap<>();
    static {
        GENERATORS.put("member", CodeGenerator::memberNo);
        GENERATORS.put("order", CodeGenerator::orderNo);
        GENERATORS.put("product", CodeGenerator::productCode);
        GENERATORS.put("appointment", CodeGenerator::appointmentNo);
        GENERATORS.put("cashier", CodeGenerator::cashierNo);
        GENERATORS.put("boarding", CodeGenerator::boardingNo);
        GENERATORS.put("stockIn", CodeGenerator::stockInNo);
        GENERATORS.put("stockOut", CodeGenerator::stockOutNo);
        GENERATORS.put("stockTransfer", CodeGenerator::stockTransferNo);
        GENERATORS.put("refund", CodeGenerator::refundNo);
        GENERATORS.put("coupon", CodeGenerator::couponNo);
    }

    @Operation(summary = "生成业务编码")
    @GetMapping("/code/{type}")
    public R<String> generateCode(@PathVariable String type) {
        java.util.function.Supplier<String> gen = GENERATORS.get(type);
        if (gen == null) return R.fail("未知编码类型: " + type);
        return R.ok(gen.get());
    }
}