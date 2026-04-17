package com.suda.ragassistant.common.util;

import java.util.UUID;

public final class IdGenerator {

    private IdGenerator() {
    }

    public static String shortUuid() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
