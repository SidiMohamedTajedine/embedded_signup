package com.example.myproject.web.rest;

import static com.example.myproject.domain.User_.authorities;
import static com.example.myproject.security.SecurityUtils.AUTHORITIES_KEY;
import static com.example.myproject.security.SecurityUtils.JWT_ALGORITHM;

import com.example.myproject.domain.Application;
import com.example.myproject.domain.TokensApp;
import com.example.myproject.repository.ApplicationRepository;
import com.example.myproject.repository.TokensAppRepository;
import com.example.myproject.web.rest.errors.BadRequestAlertException;
import java.net.URI;
import java.net.URISyntaxException;
// Remplacez par le chemin correct vers votre classe Application
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.ResponseUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link com.example.myproject.domain.TokensApp}.
 */
@RestController
@RequestMapping("/api/tokens-apps")
@Transactional
public class TokensAppResource {

    private final Logger log = LoggerFactory.getLogger(TokensAppResource.class);

    private static final String ENTITY_NAME = "tokensApp";

    @Value("${jhipster.clientApp.name}")
    private String applicationName;

    @Value("${jhipster.security.authentication.jwt.token-validity-in-seconds:0}")
    private long tokenValidityInSeconds;

    private JwtEncoder jwtEncoder;

    private final TokensAppRepository tokensAppRepository;
    private final ApplicationRepository applicationRepository;

    public TokensAppResource(TokensAppRepository tokensAppRepository, JwtEncoder jwtEncoder, ApplicationRepository applicationRepository) {
        this.tokensAppRepository = tokensAppRepository;
        this.applicationRepository = applicationRepository;
        this.jwtEncoder = jwtEncoder;
    }

    /**
     * {@code POST  /tokens-apps} : Create a new tokensApp.
     *
     * @param tokensApp the tokensApp to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new tokensApp, or with status {@code 400 (Bad Request)} if the tokensApp has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<TokensApp> createTokensApp(@RequestBody TokensApp tokensApp) throws URISyntaxException {
        log.debug("REST request to save TokensApp : {}", tokensApp);
        if (tokensApp.getId() != null) {
            throw new BadRequestAlertException("A new tokensApp cannot already have an ID", ENTITY_NAME, "idexists");
        }
        tokensApp = tokensAppRepository.save(tokensApp);
        return ResponseEntity.created(new URI("/api/tokens-apps/" + tokensApp.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, tokensApp.getId().toString()))
            .body(tokensApp);
    }

    public String createToken(Application application) {
        Instant now = Instant.now();
        Instant validity = now.plus(this.tokenValidityInSeconds, ChronoUnit.SECONDS);
        // @formatter:off
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuedAt(now)
            .expiresAt(validity)
            .subject("Application ID: " + application.getName())
            .claim(AUTHORITIES_KEY, authorities)
            .build();

        JwsHeader jwsHeader = JwsHeader.with(JWT_ALGORITHM).build();

        return this.jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, claims)).getTokenValue();
    }

    public String generateTokenForApplication(Application application,TokensApp tokensApp) {
        String token = this.createToken(application);  // Passe l'ID de l'application à createToken
        

        //String token = this.createToken(application);
        LocalDate currentDate = LocalDate.now();

        // Ajouter trois mois à la date actuelle
        LocalDate expirationDate = currentDate.plusMonths(3);
        ZonedDateTime expirationDateTime = expirationDate.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault());
        tokensApp.setToken(token);  // Met à jour le token
        tokensApp.setDateExpiration(expirationDateTime);  // Met à jour la date d'expiration
        tokensAppRepository.save(tokensApp);  // Sauvegarde l'enregistrement existant
       

    return token;





       // TokensApp tokenApp= new TokensApp();
        //tokenApp.setToken(token);
        //tokenApp.setDateExpiration(expirationDateTime);
       // tokenApp.setToken(tokenApp);
        //tokensAppRepository.save(tokenApp);
        //return token;
    }

    @PostMapping("generateToken/{id}")
    public String generateTokenForApplication(@PathVariable(value = "id") final Integer id) {
    Optional<TokensApp> optionalTokensApp = this.tokensAppRepository.findById(id);

    if (optionalTokensApp.isPresent()) {
        TokensApp tokensApp = optionalTokensApp.orElse(null);

        // Récupère l'entité Application associée
        Application application = tokensApp.getApplication();
        if (application != null) {
            return this.generateTokenForApplication(application,tokensApp);
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Application non associée à TokensApp.");
        }
    } else {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "TokensApp non trouvé avec l'id : " + id);
    }
}

    /**
     * {@code PUT  /tokens-apps/:id} : Updates an existing tokensApp.
     *
     * @param id the id of the tokensApp to save.
     * @param tokensApp the tokensApp to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated tokensApp,
     * or with status {@code 400 (Bad Request)} if the tokensApp is not valid,
     * or with status {@code 500 (Internal Server Error)} if the tokensApp couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<TokensApp> updateTokensApp(
        @PathVariable(value = "id", required = false) final Integer id,
        @RequestBody TokensApp tokensApp
    ) throws URISyntaxException {
        log.debug("REST request to update TokensApp : {}, {}", id, tokensApp);
        if (tokensApp.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, tokensApp.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!tokensAppRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        tokensApp = tokensAppRepository.save(tokensApp);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, tokensApp.getId().toString()))
            .body(tokensApp);
    }

    /**
     * {@code PATCH  /tokens-apps/:id} : Partial updates given fields of an existing tokensApp, field will ignore if it is null
     *
     * @param id the id of the tokensApp to save.
     * @param tokensApp the tokensApp to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated tokensApp,
     * or with status {@code 400 (Bad Request)} if the tokensApp is not valid,
     * or with status {@code 404 (Not Found)} if the tokensApp is not found,
     * or with status {@code 500 (Internal Server Error)} if the tokensApp couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<TokensApp> partialUpdateTokensApp(
        @PathVariable(value = "id", required = false) final Integer id,
        @RequestBody TokensApp tokensApp
    ) throws URISyntaxException {
        log.debug("REST request to partial update TokensApp partially : {}, {}", id, tokensApp);
        if (tokensApp.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, tokensApp.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!tokensAppRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<TokensApp> result = tokensAppRepository
            .findById(tokensApp.getId())
            .map(existingTokensApp -> {
                if (tokensApp.getDateExpiration() != null) {
                    existingTokensApp.setDateExpiration(tokensApp.getDateExpiration());
                }
                if (tokensApp.getToken() != null) {
                    existingTokensApp.setToken(tokensApp.getToken());
                }
                if (tokensApp.getIsExpired() != null) {
                    existingTokensApp.setIsExpired(tokensApp.getIsExpired());
                }

                return existingTokensApp;
            })
            .map(tokensAppRepository::save);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, tokensApp.getId().toString())
        );
    }

    /**
     * {@code GET  /tokens-apps} : get all the tokensApps.
     *
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of tokensApps in body.
     */
    @GetMapping("")
    public List<TokensApp> getAllTokensApps() {
        log.debug("REST request to get all TokensApps");
        return tokensAppRepository.findAll();
    }

    /**
     * {@code GET  /tokens-apps/:id} : get the "id" tokensApp.
     *
     * @param id the id of the tokensApp to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the tokensApp, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<TokensApp> getTokensApp(@PathVariable("id") Integer id) {
        log.debug("REST request to get TokensApp : {}", id);
        Optional<TokensApp> tokensApp = tokensAppRepository.findById(id);
        return ResponseUtil.wrapOrNotFound(tokensApp);
    }

    /**
     * {@code DELETE  /tokens-apps/:id} : delete the "id" tokensApp.
     *
     * @param id the id of the tokensApp to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTokensApp(@PathVariable("id") Integer id) {
        log.debug("REST request to delete TokensApp : {}", id);
        tokensAppRepository.deleteById(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }
}
