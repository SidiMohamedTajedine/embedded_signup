package com.example.myproject.domain;

import static com.example.myproject.domain.PlanabonnementTestSamples.*;
import static com.example.myproject.domain.ReferentielTestSamples.*;
import static com.example.myproject.domain.ServiceTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.myproject.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class PlanabonnementTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Planabonnement.class);
        Planabonnement planabonnement1 = getPlanabonnementSample1();
        Planabonnement planabonnement2 = new Planabonnement();
        assertThat(planabonnement1).isNotEqualTo(planabonnement2);

        planabonnement2.setId(planabonnement1.getId());
        assertThat(planabonnement1).isEqualTo(planabonnement2);

        planabonnement2 = getPlanabonnementSample2();
        assertThat(planabonnement1).isNotEqualTo(planabonnement2);
    }

    @Test
    void abpSeviceTest() {
        Planabonnement planabonnement = getPlanabonnementRandomSampleGenerator();
        Service serviceBack = getServiceRandomSampleGenerator();

        planabonnement.setAbpSevice(serviceBack);
        assertThat(planabonnement.getAbpSevice()).isEqualTo(serviceBack);

        planabonnement.abpSevice(null);
        assertThat(planabonnement.getAbpSevice()).isNull();
    }

    @Test
    void abptypeTest() {
        Planabonnement planabonnement = getPlanabonnementRandomSampleGenerator();
        Referentiel referentielBack = getReferentielRandomSampleGenerator();

        planabonnement.setAbptype(referentielBack);
        assertThat(planabonnement.getAbptype()).isEqualTo(referentielBack);

        planabonnement.abptype(null);
        assertThat(planabonnement.getAbptype()).isNull();
    }
}
