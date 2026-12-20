package com.tmswms.common.util;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

public final class CodeGenerator {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyMMddHHmmss")
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private CodeGenerator() {
    }

    public static String generate(String prefix) {
        int rand = ThreadLocalRandom.current().nextInt(100, 1000);
        return prefix + "-" + TS.format(Instant.now()) + "-" + rand;
    }
}
