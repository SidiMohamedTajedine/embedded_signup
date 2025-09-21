package com.example.myproject.web.rest;

import com.example.myproject.domain.Planabonnement;
import com.example.myproject.repository.PlanabonnementRepository;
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
 * REST controller for managing {@link com.example.myproject.domain.Planabonnement}.
 */
@RestController
@RequestMapping("/api/planabonnements")
@Transactional
public class PlanabonnementResource {

    private final Logger log = LoggerFactory.getLogger(PlanabonnementResource.class);

    private static final String ENTITY_NAME = "planabonnement";

    @Value("${jhipster.clientApp.name}")
    private String applicationName;

    private final PlanabonnementRepository planabonnementRepository;

    public PlanabonnementResource(PlanabonnementRepository planabonnementRepository) {
        this.planabonnementRepository = planabonnementRepository;
    }

    /**
     * {@code POST  /planabonnements} : Create a new planabonnement.
     *
     * @param planabonnement the planabonnement to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new planabonnement, or with status {@code 400 (Bad Request)} if the planabonnement has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<Planabonnement> createPlanabonnement(@RequestBody Planabonnement planabonnement) throws URISyntaxException {
        log.debug("REST request to save Planabonnement : {}", planabonnement);
        if (planabonnement.getId() != null) {
            throw new BadRequestAlertException("A new planabonnement cannot already have an ID", ENTITY_NAME, "idexists");
        }
        planabonnement = planabonnementRepository.save(planabonnement);
        return ResponseEntity.created(new URI("/api/planabonnements/" + planabonnement.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, planabonnement.getId().toString()))
            .body(planabonnement);
    }

    /**
     * {@code PUT  /planabonnements/:id} : Updates an existing planabonnement.
     *
     * @param id the id of the planabonnement to save.
     * @param planabonnement the planabonnement to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated planabonnement,
     * or with status {@code 400 (Bad Request)} if the planabonnement is not valid,
     * or with status {@code 500 (Internal Server Error)} if the planabonnement couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<Planabonnement> updatePlanabonnement(
        @PathVariable(value = "id", required = false) final Long id,
        @RequestBody Planabonnement planabonnement
    ) throws URISyntaxException {
        log.debug("REST request to update Planabonnement : {}, {}", id, planabonnement);
        if (planabonnement.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, planabonnement.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!planabonnementRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        planabonnement = planabonnementRepository.save(planabonnement);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, planabonnement.getId().toString()))
            .body(planabonnement);
    }

    /**
     * {@code PATCH  /planabonnements/:id} : Partial updates given fields of an existing planabonnement, field will ignore if it is null
     *
     * @param id the id of the planabonnement to save.
     * @param planabonnement the planabonnement to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated planabonnement,
     * or with status {@code 400 (Bad Request)} if the planabonnement is not valid,
     * or with status {@code 404 (Not Found)} if the planabonnement is not found,
     * or with status {@code 500 (Internal Server Error)} if the planabonnement couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<Planabonnement> partialUpdatePlanabonnement(
        @PathVariable(value = "id", required = false) final Long id,
        @RequestBody Planabonnement planabonnement
    ) throws URISyntaxException {
        log.debug("REST request to partial update Planabonnement partially : {}, {}", id, planabonnement);
        if (planabonnement.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, planabonnement.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!planabonnementRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<Planabonnement> result = planabonnementRepository
            .findById(planabonnement.getId())
            .map(existingPlanabonnement -> {
                if (planabonnement.getAbpPrix() != null) {
                    existingPlanabonnement.setAbpPrix(planabonnement.getAbpPrix());
                }
                if (planabonnement.getAbpNbrAcces() != null) {
                    existingPlanabonnement.setAbpNbrAcces(planabonnement.getAbpNbrAcces());
                }

                return existingPlanabonnement;
            })
            .map(planabonnementRepository::save);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, planabonnement.getId().toString())
        );
    }

    /**
     * {@code GET  /planabonnements} : get all the planabonnements.
     *
     * @param pageable the pagination information.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of planabonnements in body.
     */
    @GetMapping("")
    public ResponseEntity<List<Planabonnement>> getAllPlanabonnements(@org.springdoc.core.annotations.ParameterObject Pageable pageable) {
        log.debug("REST request to get a page of Planabonnements");
        Page<Planabonnement> page = planabonnementRepository.findAll(pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /planabonnements/:id} : get the "id" planabonnement.
     *
     * @param id the id of the planabonnement to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the planabonnement, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Planabonnement> getPlanabonnement(@PathVariable("id") Long id) {
        log.debug("REST request to get Planabonnement : {}", id);
        Optional<Planabonnement> planabonnement = planabonnementRepository.findById(id);
        return ResponseUtil.wrapOrNotFound(planabonnement);
    }

    /**
     * {@code DELETE  /planabonnements/:id} : delete the "id" planabonnement.
     *
     * @param id the id of the planabonnement to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePlanabonnement(@PathVariable("id") Long id) {
        log.debug("REST request to delete Planabonnement : {}", id);
        planabonnementRepository.deleteById(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }
}
