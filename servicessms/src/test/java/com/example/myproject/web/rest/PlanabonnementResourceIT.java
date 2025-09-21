package com.example.myproject.web.rest;

import static com.example.myproject.domain.PlanabonnementAsserts.*;
import static com.example.myproject.web.rest.TestUtil.createUpdateProxyForBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.myproject.IntegrationTest;
import com.example.myproject.domain.Planabonnement;
import com.example.myproject.repository.PlanabonnementRepository;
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
 * Integration tests for the {@link PlanabonnementResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class PlanabonnementResourceIT {

    private static final Double DEFAULT_ABP_PRIX = 1D;
    private static final Double UPDATED_ABP_PRIX = 2D;

    private static final Integer DEFAULT_ABP_NBR_ACCES = 1;
    private static final Integer UPDATED_ABP_NBR_ACCES = 2;

    private static final String ENTITY_API_URL = "/api/planabonnements";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static Random random = new Random();
    private static AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));

    @Autowired
    private ObjectMapper om;

    @Autowired
    private PlanabonnementRepository planabonnementRepository;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restPlanabonnementMockMvc;

    private Planabonnement planabonnement;

    private Planabonnement insertedPlanabonnement;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Planabonnement createEntity(EntityManager em) {
        Planabonnement planabonnement = new Planabonnement().abpPrix(DEFAULT_ABP_PRIX).abpNbrAcces(DEFAULT_ABP_NBR_ACCES);
        return planabonnement;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Planabonnement createUpdatedEntity(EntityManager em) {
        Planabonnement planabonnement = new Planabonnement().abpPrix(UPDATED_ABP_PRIX).abpNbrAcces(UPDATED_ABP_NBR_ACCES);
        return planabonnement;
    }

    @BeforeEach
    public void initTest() {
        planabonnement = createEntity(em);
    }

    @AfterEach
    public void cleanup() {
        if (insertedPlanabonnement != null) {
            planabonnementRepository.delete(insertedPlanabonnement);
            insertedPlanabonnement = null;
        }
    }

    @Test
    @Transactional
    void createPlanabonnement() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the Planabonnement
        var returnedPlanabonnement = om.readValue(
            restPlanabonnementMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(planabonnement)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            Planabonnement.class
        );

        // Validate the Planabonnement in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        assertPlanabonnementUpdatableFieldsEquals(returnedPlanabonnement, getPersistedPlanabonnement(returnedPlanabonnement));

        insertedPlanabonnement = returnedPlanabonnement;
    }

    @Test
    @Transactional
    void createPlanabonnementWithExistingId() throws Exception {
        // Create the Planabonnement with an existing ID
        planabonnement.setId(1L);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restPlanabonnementMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(planabonnement)))
            .andExpect(status().isBadRequest());

        // Validate the Planabonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void getAllPlanabonnements() throws Exception {
        // Initialize the database
        insertedPlanabonnement = planabonnementRepository.saveAndFlush(planabonnement);

        // Get all the planabonnementList
        restPlanabonnementMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(planabonnement.getId().intValue())))
            .andExpect(jsonPath("$.[*].abpPrix").value(hasItem(DEFAULT_ABP_PRIX.doubleValue())))
            .andExpect(jsonPath("$.[*].abpNbrAcces").value(hasItem(DEFAULT_ABP_NBR_ACCES)));
    }

    @Test
    @Transactional
    void getPlanabonnement() throws Exception {
        // Initialize the database
        insertedPlanabonnement = planabonnementRepository.saveAndFlush(planabonnement);

        // Get the planabonnement
        restPlanabonnementMockMvc
            .perform(get(ENTITY_API_URL_ID, planabonnement.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(planabonnement.getId().intValue()))
            .andExpect(jsonPath("$.abpPrix").value(DEFAULT_ABP_PRIX.doubleValue()))
            .andExpect(jsonPath("$.abpNbrAcces").value(DEFAULT_ABP_NBR_ACCES));
    }

    @Test
    @Transactional
    void getNonExistingPlanabonnement() throws Exception {
        // Get the planabonnement
        restPlanabonnementMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingPlanabonnement() throws Exception {
        // Initialize the database
        insertedPlanabonnement = planabonnementRepository.saveAndFlush(planabonnement);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the planabonnement
        Planabonnement updatedPlanabonnement = planabonnementRepository.findById(planabonnement.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedPlanabonnement are not directly saved in db
        em.detach(updatedPlanabonnement);
        updatedPlanabonnement.abpPrix(UPDATED_ABP_PRIX).abpNbrAcces(UPDATED_ABP_NBR_ACCES);

        restPlanabonnementMockMvc
            .perform(
                put(ENTITY_API_URL_ID, updatedPlanabonnement.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(updatedPlanabonnement))
            )
            .andExpect(status().isOk());

        // Validate the Planabonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedPlanabonnementToMatchAllProperties(updatedPlanabonnement);
    }

    @Test
    @Transactional
    void putNonExistingPlanabonnement() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        planabonnement.setId(longCount.incrementAndGet());

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restPlanabonnementMockMvc
            .perform(
                put(ENTITY_API_URL_ID, planabonnement.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(planabonnement))
            )
            .andExpect(status().isBadRequest());

        // Validate the Planabonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchPlanabonnement() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        planabonnement.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restPlanabonnementMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(planabonnement))
            )
            .andExpect(status().isBadRequest());

        // Validate the Planabonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamPlanabonnement() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        planabonnement.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restPlanabonnementMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(planabonnement)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Planabonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdatePlanabonnementWithPatch() throws Exception {
        // Initialize the database
        insertedPlanabonnement = planabonnementRepository.saveAndFlush(planabonnement);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the planabonnement using partial update
        Planabonnement partialUpdatedPlanabonnement = new Planabonnement();
        partialUpdatedPlanabonnement.setId(planabonnement.getId());

        restPlanabonnementMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedPlanabonnement.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedPlanabonnement))
            )
            .andExpect(status().isOk());

        // Validate the Planabonnement in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPlanabonnementUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedPlanabonnement, planabonnement),
            getPersistedPlanabonnement(planabonnement)
        );
    }

    @Test
    @Transactional
    void fullUpdatePlanabonnementWithPatch() throws Exception {
        // Initialize the database
        insertedPlanabonnement = planabonnementRepository.saveAndFlush(planabonnement);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the planabonnement using partial update
        Planabonnement partialUpdatedPlanabonnement = new Planabonnement();
        partialUpdatedPlanabonnement.setId(planabonnement.getId());

        partialUpdatedPlanabonnement.abpPrix(UPDATED_ABP_PRIX).abpNbrAcces(UPDATED_ABP_NBR_ACCES);

        restPlanabonnementMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedPlanabonnement.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedPlanabonnement))
            )
            .andExpect(status().isOk());

        // Validate the Planabonnement in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPlanabonnementUpdatableFieldsEquals(partialUpdatedPlanabonnement, getPersistedPlanabonnement(partialUpdatedPlanabonnement));
    }

    @Test
    @Transactional
    void patchNonExistingPlanabonnement() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        planabonnement.setId(longCount.incrementAndGet());

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restPlanabonnementMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, planabonnement.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(planabonnement))
            )
            .andExpect(status().isBadRequest());

        // Validate the Planabonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchPlanabonnement() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        planabonnement.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restPlanabonnementMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(planabonnement))
            )
            .andExpect(status().isBadRequest());

        // Validate the Planabonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamPlanabonnement() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        planabonnement.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restPlanabonnementMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(planabonnement)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Planabonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deletePlanabonnement() throws Exception {
        // Initialize the database
        insertedPlanabonnement = planabonnementRepository.saveAndFlush(planabonnement);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the planabonnement
        restPlanabonnementMockMvc
            .perform(delete(ENTITY_API_URL_ID, planabonnement.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return planabonnementRepository.count();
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

    protected Planabonnement getPersistedPlanabonnement(Planabonnement planabonnement) {
        return planabonnementRepository.findById(planabonnement.getId()).orElseThrow();
    }

    protected void assertPersistedPlanabonnementToMatchAllProperties(Planabonnement expectedPlanabonnement) {
        assertPlanabonnementAllPropertiesEquals(expectedPlanabonnement, getPersistedPlanabonnement(expectedPlanabonnement));
    }

    protected void assertPersistedPlanabonnementToMatchUpdatableProperties(Planabonnement expectedPlanabonnement) {
        assertPlanabonnementAllUpdatablePropertiesEquals(expectedPlanabonnement, getPersistedPlanabonnement(expectedPlanabonnement));
    }
}
