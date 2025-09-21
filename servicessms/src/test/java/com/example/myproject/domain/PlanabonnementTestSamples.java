package com.example.myproject.domain;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class PlanabonnementTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + (2 * Short.MAX_VALUE));

    public static Planabonnement getPlanabonnementSample1() {
        return new Planabonnement().id(1L).abpNbrAcces(1);
    }

    public static Planabonnement getPlanabonnementSample2() {
        return new Planabonnement().id(2L).abpNbrAcces(2);
    }

    public static Planabonnement getPlanabonnementRandomSampleGenerator() {
        return new Planabonnement().id(longCount.incrementAndGet()).abpNbrAcces(intCount.incrementAndGet());
    }
}
