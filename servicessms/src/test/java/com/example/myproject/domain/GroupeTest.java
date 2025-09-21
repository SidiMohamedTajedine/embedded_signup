package com.example.myproject.domain;

import static com.example.myproject.domain.ExtendedUserTestSamples.getExtendedUserRandomSampleGenerator;
import static com.example.myproject.domain.GroupeTestSamples.getGroupeRandomSampleGenerator;
import static com.example.myproject.domain.GroupeTestSamples.getGroupeSample1;
import static com.example.myproject.domain.GroupeTestSamples.getGroupeSample2;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.myproject.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class GroupeTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Groupe.class);
        Groupe groupe1 = getGroupeSample1();
        Groupe groupe2 = new Groupe();
        assertThat(groupe1).isNotEqualTo(groupe2);

        groupe2.setId(groupe1.getId());
        assertThat(groupe1).isEqualTo(groupe2);

        groupe2 = getGroupeSample2();
        assertThat(groupe1).isNotEqualTo(groupe2);
    }

    @Test
    void extendedUserTest() {
        Groupe groupe = getGroupeRandomSampleGenerator();
        ExtendedUser extendedUserBack = getExtendedUserRandomSampleGenerator();

        groupe.setExtendedUser(extendedUserBack);
        assertThat(groupe.getExtendedUser()).isEqualTo(extendedUserBack);

        groupe.extendedUser(null);
        assertThat(groupe.getExtendedUser()).isNull();
    }
}
