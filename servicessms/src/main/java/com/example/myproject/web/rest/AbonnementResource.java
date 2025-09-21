package com.example.myproject.web.rest;

import com.example.myproject.domain.Abonnement;
import com.example.myproject.domain.ExtendedUser;
import com.example.myproject.repository.AbonnementRepository;
import com.example.myproject.repository.ExtendedUserRepository;
import com.example.myproject.security.SecurityUtils;
import com.example.myproject.web.rest.errors.BadRequestAlertException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link com.example.myproject.domain.Abonnement}.
 */
@RestController
@RequestMapping("/api/abonnements")
@Transactional
public class AbonnementResource {

    private final Logger log = LoggerFactory.getLogger(AbonnementResource.class);

    private static final String ENTITY_NAME = "abonnement";
    private final ExtendedUserRepository extendedUserRepository;

    @Value("${jhipster.clientApp.name}")
    private String applicationName;

    private final AbonnementRepository abonnementRepository;

    public AbonnementResource(AbonnementRepository abonnementRepository, ExtendedUserRepository extendedUserRepository) {
        this.abonnementRepository = abonnementRepository;
        this.extendedUserRepository = extendedUserRepository;
    }

    /**
     * {@code POST  /abonnements} : Create a new abonnement.
     *
     * @param abonnement the abonnement to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new abonnement, or with status {@code 400 (Bad Request)} if the abonnement has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<Abonnement> createAbonnement(@RequestBody Abonnement abonnement) throws URISyntaxException {
        log.debug("REST request to save Abonnement : {}", abonnement);
        if (abonnement.getId() != null) {
            throw new BadRequestAlertException("A new abonnement cannot already have an ID", ENTITY_NAME, "idexists");
        }
        abonnement = abonnementRepository.save(abonnement);
        return ResponseEntity.created(new URI("/api/abonnements/" + abonnement.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, abonnement.getId().toString()))
            .body(abonnement);
    }

    /**
     * {@code PUT  /abonnements/:id} : Updates an existing abonnement.
     *
     * @param id the id of the abonnement to save.
     * @param abonnement the abonnement to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated abonnement,
     * or with status {@code 400 (Bad Request)} if the abonnement is not valid,
     * or with status {@code 500 (Internal Server Error)} if the abonnement couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<Abonnement> updateAbonnement(
        @PathVariable(value = "id", required = false) final Long id,
        @RequestBody Abonnement abonnement
    ) throws URISyntaxException {
        log.debug("REST request to update Abonnement : {}, {}", id, abonnement);
        if (abonnement.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, abonnement.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!abonnementRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        abonnement = abonnementRepository.save(abonnement);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, abonnement.getId().toString()))
            .body(abonnement);
    }

    /**
     * {@code PATCH  /abonnements/:id} : Partial updates given fields of an existing abonnement, field will ignore if it is null
     *
     * @param id the id of the abonnement to save.
     * @param abonnement the abonnement to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated abonnement,
     * or with status {@code 400 (Bad Request)} if the abonnement is not valid,
     * or with status {@code 404 (Not Found)} if the abonnement is not found,
     * or with status {@code 500 (Internal Server Error)} if the abonnement couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<Abonnement> partialUpdateAbonnement(
        @PathVariable(value = "id", required = false) final Long id,
        @RequestBody Abonnement abonnement
    ) throws URISyntaxException {
        log.debug("REST request to partial update Abonnement partially : {}, {}", id, abonnement);
        if (abonnement.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, abonnement.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!abonnementRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<Abonnement> result = abonnementRepository
            .findById(abonnement.getId())
            .map(existingAbonnement -> {
                if (abonnement.getAboStatut() != null) {
                    existingAbonnement.setAboStatut(abonnement.getAboStatut());
                }
                if (abonnement.getAboCompteur() != null) {
                    existingAbonnement.setAboCompteur(abonnement.getAboCompteur());
                }

                return existingAbonnement;
            })
            .map(abonnementRepository::save);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, abonnement.getId().toString())
        );
    }

    /**
     * {@code GET  /abonnements} : get all the abonnements.
     *
     * @param pageable the pagination information.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of abonnements in body.
     */
    @GetMapping("")
    public ResponseEntity<List<Abonnement>> getAllAbonnements(@org.springdoc.core.annotations.ParameterObject Pageable pageable) {
        log.debug("REST request to get a page of Abonnements");
        Page<Abonnement> page = abonnementRepository.findAll(pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /abonnements/:id} : get the "id" abonnement.
     *
     * @param id the id of the abonnement to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the abonnement, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Abonnement> getAbonnement(@PathVariable("id") Long id) {
        log.debug("REST request to get Abonnement : {}", id);
        Optional<Abonnement> abonnement = abonnementRepository.findById(id);
        return ResponseUtil.wrapOrNotFound(abonnement);
    }

    /**
     * {@code DELETE  /abonnements/:id} : delete the "id" abonnement.
     *
     * @param id the id of the abonnement to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAbonnement(@PathVariable("id") Long id) {
        log.debug("REST request to delete Abonnement : {}", id);
        abonnementRepository.deleteById(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }

    @GetMapping("/user")
    public ResponseEntity<Abonnement> getAbonnementForUser() {
        String login = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new IllegalStateException("L'utilisateur n'est pas authentifié."));

        ExtendedUser extendedUser = extendedUserRepository
            .findOneByUserLogin(login)
            .orElseThrow(() -> new IllegalStateException("Utilisateur étendu non trouvé pour ce login."));

        Optional<Abonnement> abonnement = abonnementRepository.findByAboUser_Id(extendedUser.getId());

        return ResponseUtil.wrapOrNotFound(abonnement);
    }
}
