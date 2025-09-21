package com.example.myproject.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public class ExtendedUserTestSamples {

    private static final Random random = new Random();
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + (2 * Short.MAX_VALUE));

    public static ExtendedUser getExtendedUserSample1() {
        return new ExtendedUser().id(1).address("address1");
    }

    public static ExtendedUser getExtendedUserSample2() {
        return new ExtendedUser().id(2).address("address2");
    }

    public static ExtendedUser getExtendedUserRandomSampleGenerator() {
        return new ExtendedUser().id(intCount.incrementAndGet()).address(UUID.randomUUID().toString());
    }
}
