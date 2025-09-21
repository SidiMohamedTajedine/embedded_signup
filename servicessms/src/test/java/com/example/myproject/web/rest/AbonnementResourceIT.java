package com.example.myproject.web.rest;

import static com.example.myproject.domain.AbonnementAsserts.*;
import static com.example.myproject.web.rest.TestUtil.createUpdateProxyForBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.myproject.IntegrationTest;
import com.example.myproject.domain.Abonnement;
import com.example.myproject.repository.AbonnementRepository;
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
 * Integration tests for the {@link AbonnementResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class AbonnementResourceIT {

    private static final String DEFAULT_ABO_STATUT = "AAAAAAAAAA";
    private static final String UPDATED_ABO_STATUT = "BBBBBBBBBB";

    private static final Integer DEFAULT_ABO_COMPTEUR = 1;
    private static final Integer UPDATED_ABO_COMPTEUR = 2;

    private static final String ENTITY_API_URL = "/api/abonnements";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static Random random = new Random();
    private static AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));

    @Autowired
    private ObjectMapper om;

    @Autowired
    private AbonnementRepository abonnementRepository;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restAbonnementMockMvc;

    private Abonnement abonnement;

    private Abonnement insertedAbonnement;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Abonnement createEntity(EntityManager em) {
        Abonnement abonnement = new Abonnement().aboStatut(DEFAULT_ABO_STATUT).aboCompteur(DEFAULT_ABO_COMPTEUR);
        return abonnement;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Abonnement createUpdatedEntity(EntityManager em) {
        Abonnement abonnement = new Abonnement().aboStatut(UPDATED_ABO_STATUT).aboCompteur(UPDATED_ABO_COMPTEUR);
        return abonnement;
    }

    @BeforeEach
    public void initTest() {
        abonnement = createEntity(em);
    }

    @AfterEach
    public void cleanup() {
        if (insertedAbonnement != null) {
            abonnementRepository.delete(insertedAbonnement);
            insertedAbonnement = null;
        }
    }

    @Test
    @Transactional
    void createAbonnement() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the Abonnement
        var returnedAbonnement = om.readValue(
            restAbonnementMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(abonnement)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            Abonnement.class
        );

        // Validate the Abonnement in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        assertAbonnementUpdatableFieldsEquals(returnedAbonnement, getPersistedAbonnement(returnedAbonnement));

        insertedAbonnement = returnedAbonnement;
    }

    @Test
    @Transactional
    void createAbonnementWithExistingId() throws Exception {
        // Create the Abonnement with an existing ID
        abonnement.setId(1L);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restAbonnementMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(abonnement)))
            .andExpect(status().isBadRequest());

        // Validate the Abonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void getAllAbonnements() throws Exception {
        // Initialize the database
        insertedAbonnement = abonnementRepository.saveAndFlush(abonnement);

        // Get all the abonnementList
        restAbonnementMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(abonnement.getId().intValue())))
            .andExpect(jsonPath("$.[*].aboStatut").value(hasItem(DEFAULT_ABO_STATUT)))
            .andExpect(jsonPath("$.[*].aboCompteur").value(hasItem(DEFAULT_ABO_COMPTEUR)));
    }

    @Test
    @Transactional
    void getAbonnement() throws Exception {
        // Initialize the database
        insertedAbonnement = abonnementRepository.saveAndFlush(abonnement);

        // Get the abonnement
        restAbonnementMockMvc
            .perform(get(ENTITY_API_URL_ID, abonnement.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(abonnement.getId().intValue()))
            .andExpect(jsonPath("$.aboStatut").value(DEFAULT_ABO_STATUT))
            .andExpect(jsonPath("$.aboCompteur").value(DEFAULT_ABO_COMPTEUR));
    }

    @Test
    @Transactional
    void getNonExistingAbonnement() throws Exception {
        // Get the abonnement
        restAbonnementMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingAbonnement() throws Exception {
        // Initialize the database
        insertedAbonnement = abonnementRepository.saveAndFlush(abonnement);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the abonnement
        Abonnement updatedAbonnement = abonnementRepository.findById(abonnement.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedAbonnement are not directly saved in db
        em.detach(updatedAbonnement);
        updatedAbonnement.aboStatut(UPDATED_ABO_STATUT).aboCompteur(UPDATED_ABO_COMPTEUR);

        restAbonnementMockMvc
            .perform(
                put(ENTITY_API_URL_ID, updatedAbonnement.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(updatedAbonnement))
            )
            .andExpect(status().isOk());

        // Validate the Abonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedAbonnementToMatchAllProperties(updatedAbonnement);
    }

    @Test
    @Transactional
    void putNonExistingAbonnement() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        abonnement.setId(longCount.incrementAndGet());

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restAbonnementMockMvc
            .perform(
                put(ENTITY_API_URL_ID, abonnement.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(abonnement))
            )
            .andExpect(status().isBadRequest());

        // Validate the Abonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchAbonnement() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        abonnement.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restAbonnementMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(abonnement))
            )
            .andExpect(status().isBadRequest());

        // Validate the Abonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamAbonnement() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        abonnement.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restAbonnementMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(abonnement)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Abonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateAbonnementWithPatch() throws Exception {
        // Initialize the database
        insertedAbonnement = abonnementRepository.saveAndFlush(abonnement);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the abonnement using partial update
        Abonnement partialUpdatedAbonnement = new Abonnement();
        partialUpdatedAbonnement.setId(abonnement.getId());

        partialUpdatedAbonnement.aboStatut(UPDATED_ABO_STATUT).aboCompteur(UPDATED_ABO_COMPTEUR);

        restAbonnementMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedAbonnement.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedAbonnement))
            )
            .andExpect(status().isOk());

        // Validate the Abonnement in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertAbonnementUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedAbonnement, abonnement),
            getPersistedAbonnement(abonnement)
        );
    }

    @Test
    @Transactional
    void fullUpdateAbonnementWithPatch() throws Exception {
        // Initialize the database
        insertedAbonnement = abonnementRepository.saveAndFlush(abonnement);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the abonnement using partial update
        Abonnement partialUpdatedAbonnement = new Abonnement();
        partialUpdatedAbonnement.setId(abonnement.getId());

        partialUpdatedAbonnement.aboStatut(UPDATED_ABO_STATUT).aboCompteur(UPDATED_ABO_COMPTEUR);

        restAbonnementMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedAbonnement.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedAbonnement))
            )
            .andExpect(status().isOk());

        // Validate the Abonnement in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertAbonnementUpdatableFieldsEquals(partialUpdatedAbonnement, getPersistedAbonnement(partialUpdatedAbonnement));
    }

    @Test
    @Transactional
    void patchNonExistingAbonnement() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        abonnement.setId(longCount.incrementAndGet());

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restAbonnementMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, abonnement.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(abonnement))
            )
            .andExpect(status().isBadRequest());

        // Validate the Abonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchAbonnement() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        abonnement.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restAbonnementMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(abonnement))
            )
            .andExpect(status().isBadRequest());

        // Validate the Abonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamAbonnement() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        abonnement.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restAbonnementMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(abonnement)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Abonnement in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteAbonnement() throws Exception {
        // Initialize the database
        insertedAbonnement = abonnementRepository.saveAndFlush(abonnement);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the abonnement
        restAbonnementMockMvc
            .perform(delete(ENTITY_API_URL_ID, abonnement.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return abonnementRepository.count();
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

    protected Abonnement getPersistedAbonnement(Abonnement abonnement) {
        return abonnementRepository.findById(abonnement.getId()).orElseThrow();
    }

    protected void assertPersistedAbonnementToMatchAllProperties(Abonnement expectedAbonnement) {
        assertAbonnementAllPropertiesEquals(expectedAbonnement, getPersistedAbonnement(expectedAbonnement));
    }

    protected void assertPersistedAbonnementToMatchUpdatableProperties(Abonnement expectedAbonnement) {
        assertAbonnementAllUpdatablePropertiesEquals(expectedAbonnement, getPersistedAbonnement(expectedAbonnement));
    }
}
