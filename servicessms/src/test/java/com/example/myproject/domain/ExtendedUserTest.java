package com.example.myproject.domain;

import static com.example.myproject.domain.ExtendedUserTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.myproject.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class ExtendedUserTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(ExtendedUser.class);
        ExtendedUser extendedUser1 = getExtendedUserSample1();
        ExtendedUser extendedUser2 = new ExtendedUser();
        assertThat(extendedUser1).isNotEqualTo(extendedUser2);

        extendedUser2.setId(extendedUser1.getId());
        assertThat(extendedUser1).isEqualTo(extendedUser2);

        extendedUser2 = getExtendedUserSample2();
        assertThat(extendedUser1).isNotEqualTo(extendedUser2);
    }
}
