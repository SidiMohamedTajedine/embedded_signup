package com.example.myproject.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class UserServiceTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));

    public static UserService getUserServiceSample1() {
        return new UserService().id(1L).urSService("urSService1").urSUser("urSUser1");
    }

    public static UserService getUserServiceSample2() {
        return new UserService().id(2L).urSService("urSService2").urSUser("urSUser2");
    }

    public static UserService getUserServiceRandomSampleGenerator() {
        return new UserService()
            .id(longCount.incrementAndGet())
            .urSService(UUID.randomUUID().toString())
            .urSUser(UUID.randomUUID().toString());
    }
}
