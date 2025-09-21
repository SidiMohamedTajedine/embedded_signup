package com.example.myproject.web.rest;

import static com.example.myproject.domain.UserServiceAsserts.*;
import static com.example.myproject.web.rest.TestUtil.createUpdateProxyForBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.myproject.IntegrationTest;
import com.example.myproject.domain.UserService;
import com.example.myproject.repository.UserServiceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration tests for the {@link UserServiceResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class UserServiceResourceIT {

    private static final String DEFAULT_UR_S_SERVICE = "AAAAAAAAAA";
    private static final String UPDATED_UR_S_SERVICE = "BBBBBBBBBB";

    private static final String DEFAULT_UR_S_USER = "AAAAAAAAAA";
    private static final String UPDATED_UR_S_USER = "BBBBBBBBBB";

    private static final String ENTITY_API_URL = "/api/user-services";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static Random random = new Random();
    private static AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));

    @Autowired
    private ObjectMapper om;

    @Autowired
    private UserServiceRepository userServiceRepository;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restUserServiceMockMvc;

    private UserService userService;

    private UserService insertedUserService;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static UserService createEntity(EntityManager em) {
        UserService userService = new UserService().urSService(DEFAULT_UR_S_SERVICE).urSUser(DEFAULT_UR_S_USER);
        return userService;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static UserService createUpdatedEntity(EntityManager em) {
        UserService userService = new UserService().urSService(UPDATED_UR_S_SERVICE).urSUser(UPDATED_UR_S_USER);
        return userService;
    }

    @BeforeEach
    public void initTest() {
        userService = createEntity(em);
    }

    @AfterEach
    public void cleanup() {
        if (insertedUserService != null) {
            userServiceRepository.delete(insertedUserService);
            insertedUserService = null;
        }
    }

    @Test
    @Transactional
    void createUserService() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the UserService
        var returnedUserService = om.readValue(
            restUserServiceMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(userService)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            UserService.class
        );

        // Validate the UserService in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        assertUserServiceUpdatableFieldsEquals(returnedUserService, getPersistedUserService(returnedUserService));

        insertedUserService = returnedUserService;
    }

    @Test
    @Transactional
    void createUserServiceWithExistingId() throws Exception {
        // Create the UserService with an existing ID
        userService.setId(1L);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restUserServiceMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(userService)))
            .andExpect(status().isBadRequest());

        // Validate the UserService in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void getAllUserServices() throws Exception {
        // Initialize the database
        insertedUserService = userServiceRepository.saveAndFlush(userService);

        // Get all the userServiceList
        restUserServiceMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(userService.getId().intValue())))
            .andExpect(jsonPath("$.[*].urSService").value(hasItem(DEFAULT_UR_S_SERVICE)))
            .andExpect(jsonPath("$.[*].urSUser").value(hasItem(DEFAULT_UR_S_USER)));
    }

    @Test
    @Transactional
    void getUserService() throws Exception {
        // Initialize the database
        insertedUserService = userServiceRepository.saveAndFlush(userService);

        // Get the userService
        restUserServiceMockMvc
            .perform(get(ENTITY_API_URL_ID, userService.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(userService.getId().intValue()))
            .andExpect(jsonPath("$.urSService").value(DEFAULT_UR_S_SERVICE))
            .andExpect(jsonPath("$.urSUser").value(DEFAULT_UR_S_USER));
    }

    @Test
    @Transactional
    void getNonExistingUserService() throws Exception {
        // Get the userService
        restUserServiceMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingUserService() throws Exception {
        // Initialize the database
        insertedUserService = userServiceRepository.saveAndFlush(userService);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the userService
        UserService updatedUserService = userServiceRepository.findById(userService.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedUserService are not directly saved in db
        em.detach(updatedUserService);
        updatedUserService.urSService(UPDATED_UR_S_SERVICE).urSUser(UPDATED_UR_S_USER);

        restUserServiceMockMvc
            .perform(
                put(ENTITY_API_URL_ID, updatedUserService.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(updatedUserService))
            )
            .andExpect(status().isOk());

        // Validate the UserService in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedUserServiceToMatchAllProperties(updatedUserService);
    }

    @Test
    @Transactional
    void putNonExistingUserService() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        userService.setId(longCount.incrementAndGet());

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restUserServiceMockMvc
            .perform(
                put(ENTITY_API_URL_ID, userService.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(userService))
            )
            .andExpect(status().isBadRequest());

        // Validate the UserService in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchUserService() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        userService.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restUserServiceMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(userService))
            )
            .andExpect(status().isBadRequest());

        // Validate the UserService in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamUserService() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        userService.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restUserServiceMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(userService)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the UserService in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateUserServiceWithPatch() throws Exception {
        // Initialize the database
        insertedUserService = userServiceRepository.saveAndFlush(userService);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the userService using partial update
        UserService partialUpdatedUserService = new UserService();
        partialUpdatedUserService.setId(userService.getId());

        partialUpdatedUserService.urSService(UPDATED_UR_S_SERVICE).urSUser(UPDATED_UR_S_USER);

        restUserServiceMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedUserService.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedUserService))
            )
            .andExpect(status().isOk());

        // Validate the UserService in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertUserServiceUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedUserService, userService),
            getPersistedUserService(userService)
        );
    }

    @Test
    @Transactional
    void fullUpdateUserServiceWithPatch() throws Exception {
        // Initialize the database
        insertedUserService = userServiceRepository.saveAndFlush(userService);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the userService using partial update
        UserService partialUpdatedUserService = new UserService();
        partialUpdatedUserService.setId(userService.getId());

        partialUpdatedUserService.urSService(UPDATED_UR_S_SERVICE).urSUser(UPDATED_UR_S_USER);

        restUserServiceMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedUserService.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedUserService))
            )
            .andExpect(status().isOk());

        // Validate the UserService in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertUserServiceUpdatableFieldsEquals(partialUpdatedUserService, getPersistedUserService(partialUpdatedUserService));
    }

    @Test
    @Transactional
    void patchNonExistingUserService() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        userService.setId(longCount.incrementAndGet());

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restUserServiceMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, userService.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(userService))
            )
            .andExpect(status().isBadRequest());

        // Validate the UserService in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchUserService() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        userService.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restUserServiceMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(userService))
            )
            .andExpect(status().isBadRequest());

        // Validate the UserService in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamUserService() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        userService.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restUserServiceMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(userService)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the UserService in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteUserService() throws Exception {
        // Initialize the database
        insertedUserService = userServiceRepository.saveAndFlush(userService);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the userService
        restUserServiceMockMvc
            .perform(delete(ENTITY_API_URL_ID, userService.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return userServiceRepository.count();
    }

    protected void assertIncrementedRepositoryCount(long countBefore) {
        assertThat(countBefore + 1).isEqualTo(getRepositoryCount());
    }

    protected void assertDecrementedRepositoryCount(long countBefore) {
        assertThat(countBefore - 1).isEqualTo(getRepositoryCount());
    }

    protected void assertSameRepositoryCount(long countBefore) {
        assertThat(countBefore).isEqualTo(getRepositoryCount());
    }

    protected UserService getPersistedUserService(UserService userService) {
        return userServiceRepository.findById(userService.getId()).orElseThrow();
    }

    protected void assertPersistedUserServiceToMatchAllProperties(UserService expectedUserService) {
        assertUserServiceAllPropertiesEquals(expectedUserService, getPersistedUserService(expectedUserService));
    }

    protected void assertPersistedUserServiceToMatchUpdatableProperties(UserService expectedUserService) {
        assertUserServiceAllUpdatablePropertiesEquals(expectedUserService, getPersistedUserService(expectedUserService));
    }
}
