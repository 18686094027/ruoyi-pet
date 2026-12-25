package org.dromara.biz.common.utils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class CodeGenerator {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private static final Map<String, AtomicInteger> SEQUENCE_MAP = new ConcurrentHashMap<>();
    private static volatile String lastDate = LocalDate.now().format(DATE_FMT);

    private static synchronized int nextSeq(String date) {
        if (!date.equals(lastDate)) {
            SEQUENCE_MAP.clear();
            lastDate = date;
        }
        return SEQUENCE_MAP.computeIfAbsent(date, k -> new AtomicInteger(0)).incrementAndGet();
    }

    public static String generate(String prefix) {
        String date = LocalDate.now().format(DATE_FMT);
        int seq = nextSeq(date);
        return String.format("%s%s%04d", prefix, date, seq);
    }

    public static String memberNo() { return generate("M"); }
    public static String orderNo() { return generate("SO"); }
    public static String productCode() { return generate("P"); }
    public static String appointmentNo() { return generate("A"); }
    public static String cashierNo() { return generate("CO"); }
    public static String boardingNo() { return generate("B"); }
    public static String stockInNo() { return generate("RI"); }
    public static String stockOutNo() { return generate("RO"); }
    public static String stockTransferNo() { return generate("RT"); }
    public static String refundNo() { return generate("RF"); }
    public static String couponNo() { return generate("CP"); }
}