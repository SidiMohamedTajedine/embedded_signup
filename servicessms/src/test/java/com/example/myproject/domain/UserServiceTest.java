package com.example.myproject.domain;

import static com.example.myproject.domain.ExtendedUserTestSamples.*;
import static com.example.myproject.domain.ServiceTestSamples.*;
import static com.example.myproject.domain.UserServiceTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.myproject.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class UserServiceTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(UserService.class);
        UserService userService1 = getUserServiceSample1();
        UserService userService2 = new UserService();
        assertThat(userService1).isNotEqualTo(userService2);

        userService2.setId(userService1.getId());
        assertThat(userService1).isEqualTo(userService2);

        userService2 = getUserServiceSample2();
        assertThat(userService1).isNotEqualTo(userService2);
    }

    @Test
    void serviceTest() {
        UserService userService = getUserServiceRandomSampleGenerator();
        Service serviceBack = getServiceRandomSampleGenerator();

        userService.setService(serviceBack);
        assertThat(userService.getService()).isEqualTo(serviceBack);

        userService.service(null);
        assertThat(userService.getService()).isNull();
    }

    @Test
    void userTest() {
        UserService userService = getUserServiceRandomSampleGenerator();
        ExtendedUser extendedUserBack = getExtendedUserRandomSampleGenerator();

        userService.setUser(extendedUserBack);
        assertThat(userService.getUser()).isEqualTo(extendedUserBack);

        userService.user(null);
        assertThat(userService.getUser()).isNull();
    }
}
