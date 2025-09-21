package com.example.myproject.web.rest;

import com.example.myproject.domain.Contact;
import com.example.myproject.domain.Groupe;
import com.example.myproject.repository.GroupeRepository;
import com.example.myproject.repository.GroupedecontactRepository;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link com.example.myproject.domain.Groupe}.
 */
@RestController
@RequestMapping("/api/groupes")
@Transactional
public class GroupeResource {

    private final Logger log = LoggerFactory.getLogger(GroupeResource.class);

    private static final String ENTITY_NAME = "groupe";
    private final GroupedecontactRepository groupedecontactRepository;

    @Value("${jhipster.clientApp.name}")
    private String applicationName;

    private final GroupeRepository groupeRepository;

    public GroupeResource(GroupedecontactRepository groupedecontactRepository, GroupeRepository groupeRepository) {
        this.groupedecontactRepository = groupedecontactRepository;
        this.groupeRepository = groupeRepository;
    }

    /**
     * {@code POST  /groupes} : Create a new groupe.
     *
     * @param groupe the groupe to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new groupe, or with status {@code 400 (Bad Request)} if the groupe has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<Groupe> createGroupe(@RequestBody Groupe groupe) throws URISyntaxException {
        log.debug("REST request to save Groupe : {}", groupe);
        if (groupe.getId() != null) {
            throw new BadRequestAlertException("A new groupe cannot already have an ID", ENTITY_NAME, "idexists");
        }
        Optional<String> currentUserLoginOpt = SecurityUtils.getCurrentUserLogin();
        if (currentUserLoginOpt.isPresent()) {
            String currentUserLogin = currentUserLoginOpt.orElseThrow(
                () -> new IllegalStateException("L'utilisateur n'est pas authentifié")
            );

            groupe.setUser_id(currentUserLogin);
            groupe = groupeRepository.save(groupe);
            return ResponseEntity.created(new URI("/api/groupes/" + groupe.getId()))
                .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, groupe.getId().toString()))
                .body(groupe);
        } else {
            return null;
        }
    }

    @GetMapping("/by-contact")
    public ResponseEntity<List<Groupe>> getGroupesByContact(
        @RequestParam("contactId") Long contactId,
        @RequestParam(value = "search", required = false) String search,
        Pageable pageable
    ) {
        // Récupération paginée depuis le repository.
        Page<Groupe> page = groupedecontactRepository.findGroupesByContactIdAndSearch(contactId, search, pageable);

        // Génération des en-têtes de pagination.
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return new ResponseEntity<>(page.getContent(), headers, HttpStatus.OK);
    }

    /**
     * GET  /{groupeId} : Récupère la liste paginée des contacts associés à un groupe.
     *
     * @param groupeId l'id du groupe
     * @param search (optionnel) terme de recherche à appliquer sur le nom ou le prénom du contact
     * @param pageable paramètres de pagination (page, size, sort, etc.)
     * @return une ResponseEntity contenant la liste paginée des contacts et les en-têtes de pagination
     */
    @GetMapping("/contact/{groupeId}")
    public ResponseEntity<List<Contact>> getContactsByGroupe(
        @PathVariable Long groupeId,
        @RequestParam(value = "search", required = false) String search,
        Pageable pageable
    ) {
        // Si le terme de recherche est vide, on le convertit en null pour ne pas filtrer.
        if (search != null && search.trim().isEmpty()) {
            search = null;
        }

        Page<Contact> page = groupedecontactRepository.findContactsByGroupeIdAndSearchNative(groupeId, search, pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return new ResponseEntity<>(page.getContent(), headers, HttpStatus.OK);
    }

    /**
     * {@code PUT  /groupes/:id} : Updates an existing groupe.
     *
     * @param id the id of the groupe to save.
     * @param groupe the groupe to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated groupe,
     * or with status {@code 400 (Bad Request)} if the groupe is not valid,
     * or with status {@code 500 (Internal Server Error)} if the groupe couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<Groupe> updateGroupe(@PathVariable(value = "id", required = false) final Long id, @RequestBody Groupe groupe)
        throws URISyntaxException {
        log.debug("REST request to update Groupe : {}, {}", id, groupe);
        if (groupe.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, groupe.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!groupeRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        groupe = groupeRepository.save(groupe);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, groupe.getId().toString()))
            .body(groupe);
    }

    /**
     * {@code PATCH  /groupes/:id} : Partial updates given fields of an existing groupe, field will ignore if it is null
     *
     * @param id the id of the groupe to save.
     * @param groupe the groupe to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated groupe,
     * or with status {@code 400 (Bad Request)} if the groupe is not valid,
     * or with status {@code 404 (Not Found)} if the groupe is not found,
     * or with status {@code 500 (Internal Server Error)} if the groupe couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<Groupe> partialUpdateGroupe(
        @PathVariable(value = "id", required = false) final Long id,
        @RequestBody Groupe groupe
    ) throws URISyntaxException {
        log.debug("REST request to partial update Groupe partially : {}, {}", id, groupe);
        if (groupe.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, groupe.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!groupeRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<Groupe> result = groupeRepository
            .findById(groupe.getId())
            .map(existingGroupe -> {
                if (groupe.getGrotitre() != null) {
                    existingGroupe.setGrotitre(groupe.getGrotitre());
                }
                if (groupe.getUser() != null) {
                    existingGroupe.setUser(groupe.getUser());
                }

                return existingGroupe;
            })
            .map(groupeRepository::save);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, groupe.getId().toString())
        );
    }

    /**
     * {@code GET  /groupes} : get all the groupes.
     *
     * @param pageable the pagination information.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of groupes in body.
     */

    @GetMapping("")
    public ResponseEntity<List<Groupe>> getAllGroupes(
        @RequestParam(value = "search", required = false) String search,
        @org.springdoc.core.annotations.ParameterObject Pageable pageable
    ) {
        log.debug("REST request to get a page of Groupes with search: {}", search);

        Page<Groupe> page;

        // Vérifier l'utilisateur connecté
        Optional<String> currentUserLoginOpt = SecurityUtils.getCurrentUserLogin();
        boolean isAdmin = SecurityUtils.hasCurrentUserAnyOfAuthorities("ROLE_ADMIN");

        if (!isAdmin && currentUserLoginOpt.isPresent()) {
            String currentUserLogin = currentUserLoginOpt.orElseThrow(
                () -> new IllegalStateException("L'utilisateur n'est pas authentifié")
            );

            if (search != null && !search.trim().isEmpty()) {
                page = groupeRepository.findByGrotitreContainingIgnoreCaseAndUserLogin(search.trim(), currentUserLogin, pageable);
            } else {
                page = groupeRepository.findByUserLogin(currentUserLogin, pageable);
            }
        } else { // Cas admin ou utilisateur non identifié
            if (search != null && !search.trim().isEmpty()) {
                page = groupeRepository.findByGrotitreContainingIgnoreCase(search.trim(), pageable);
            } else {
                page = groupeRepository.findAll(pageable);
            }
        }

        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /groupes/:id} : get the "id" groupe.
     *
     * @param id the id of the groupe to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the groupe, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Groupe> getGroupe(@PathVariable("id") Long id) {
        log.debug("REST request to get Groupe : {}", id);
        Optional<Groupe> groupe = groupeRepository.findById(id);
        return ResponseUtil.wrapOrNotFound(groupe);
    }

    /**
     * {@code DELETE  /groupes/:id} : delete the "id" groupe.
     *
     * @param id the id of the groupe to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGroupe(@PathVariable("id") Long id) {
        log.debug("REST request to delete Groupe : {}", id);
        groupeRepository.deleteById(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }
}
