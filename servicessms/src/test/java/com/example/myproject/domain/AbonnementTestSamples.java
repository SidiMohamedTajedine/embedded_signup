package com.example.myproject.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class AbonnementTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + (2 * Short.MAX_VALUE));

    public static Abonnement getAbonnementSample1() {
        return new Abonnement().id(1L).aboStatut("aboStatut1").aboCompteur(1);
    }

    public static Abonnement getAbonnementSample2() {
        return new Abonnement().id(2L).aboStatut("aboStatut2").aboCompteur(2);
    }

    public static Abonnement getAbonnementRandomSampleGenerator() {
        return new Abonnement()
            .id(longCount.incrementAndGet())
            .aboStatut(UUID.randomUUID().toString())
            .aboCompteur(intCount.incrementAndGet());
    }
}
