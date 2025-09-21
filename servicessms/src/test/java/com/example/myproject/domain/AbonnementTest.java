package com.example.myproject.domain;

import static com.example.myproject.domain.AbonnementTestSamples.*;
import static com.example.myproject.domain.ApplicationTestSamples.*;
import static com.example.myproject.domain.ExtendedUserTestSamples.*;
import static com.example.myproject.domain.PlanabonnementTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.myproject.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class AbonnementTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Abonnement.class);
        Abonnement abonnement1 = getAbonnementSample1();
        Abonnement abonnement2 = new Abonnement();
        assertThat(abonnement1).isNotEqualTo(abonnement2);

        abonnement2.setId(abonnement1.getId());
        assertThat(abonnement1).isEqualTo(abonnement2);

        abonnement2 = getAbonnementSample2();
        assertThat(abonnement1).isNotEqualTo(abonnement2);
    }

    @Test
    void applicationTest() {
        Abonnement abonnement = getAbonnementRandomSampleGenerator();
        Application applicationBack = getApplicationRandomSampleGenerator();

        abonnement.setApplication(applicationBack);
        assertThat(abonnement.getApplication()).isEqualTo(applicationBack);

        abonnement.application(null);
        assertThat(abonnement.getApplication()).isNull();
    }

    @Test
    void AboUserTest() {
        Abonnement abonnement = getAbonnementRandomSampleGenerator();
        ExtendedUser extendedUserBack = getExtendedUserRandomSampleGenerator();

        abonnement.setAboUser(extendedUserBack);
        assertThat(abonnement.getAboUser()).isEqualTo(extendedUserBack);

        abonnement.aboUser(null);
        assertThat(abonnement.getAboUser()).isNull();
    }

    @Test
    void AboPlanTest() {
        Abonnement abonnement = getAbonnementRandomSampleGenerator();
        Planabonnement planabonnementBack = getPlanabonnementRandomSampleGenerator();

        abonnement.setAboPlan(planabonnementBack);
        assertThat(abonnement.getAboPlan()).isEqualTo(planabonnementBack);

        abonnement.aboPlan(null);
        assertThat(abonnement.getAboPlan()).isNull();
    }
}
