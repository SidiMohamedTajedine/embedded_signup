package com.example.myproject.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.io.Serializable;
import java.time.ZonedDateTime;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A TokensApp.
 */
@Entity
@Table(name = "tokens_app")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class TokensApp implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Integer id;

    @Column(name = "date_expiration")
    private ZonedDateTime dateExpiration;

    @Column(name = "token")
    private String token;

    @Column(name = "is_expired")
    private Boolean isExpired;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "api", "planabonnement" }, allowSetters = true)
    private Application application;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Integer getId() {
        return this.id;
    }

    public TokensApp id(Integer id) {
        this.setId(id);
        return this;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public ZonedDateTime getDateExpiration() {
        return this.dateExpiration;
    }

    public TokensApp dateExpiration(ZonedDateTime dateExpiration) {
        this.setDateExpiration(dateExpiration);
        return this;
    }

    public void setDateExpiration(ZonedDateTime dateExpiration) {
        this.dateExpiration = dateExpiration;
    }

    public String getToken() {
        return this.token;
    }

    public TokensApp token(String token) {
        this.setToken(token);
        return this;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public Application getApplication() {
        return this.application;
    }

    public void setApplication(Application application) {
        this.application = application;
    }

    public TokensApp application(Application application) {
        this.setApplication(application);
        return this;
    }

    public Boolean getIsExpired() {
        return this.isExpired;
    }

    public TokensApp isExpired(Boolean isExpired) {
        this.setIsExpired(isExpired);
        return this;
    }

    public void setIsExpired(Boolean isExpired) {
        this.isExpired = isExpired;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TokensApp)) {
            return false;
        }
        return getId() != null && getId().equals(((TokensApp) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "TokensApp{" +
            "id=" + getId() +
            ", dateExpiration='" + getDateExpiration() + "'" +
            ", token='" + getToken() + "'" +
            ", isExpired='" + getIsExpired() + "'" +

            "}";
    }
}
