package com.example.myproject.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.io.Serializable;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A Planabonnement.
 */
@Entity
@Table(name = "planabonnement")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Planabonnement implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @Column(name = "abp_prix")
    private Double abpPrix;

    @Column(name = "abp_nbr_acces")
    private Integer abpNbrAcces;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "accessType" }, allowSetters = true)
    private Service abpSevice;

    @ManyToOne(fetch = FetchType.LAZY)
    private Referentiel abptype;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public Planabonnement id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Double getAbpPrix() {
        return this.abpPrix;
    }

    public Planabonnement abpPrix(Double abpPrix) {
        this.setAbpPrix(abpPrix);
        return this;
    }

    public void setAbpPrix(Double abpPrix) {
        this.abpPrix = abpPrix;
    }

    public Integer getAbpNbrAcces() {
        return this.abpNbrAcces;
    }

    public Planabonnement abpNbrAcces(Integer abpNbrAcces) {
        this.setAbpNbrAcces(abpNbrAcces);
        return this;
    }

    public void setAbpNbrAcces(Integer abpNbrAcces) {
        this.abpNbrAcces = abpNbrAcces;
    }

    public Service getAbpSevice() {
        return this.abpSevice;
    }

    public void setAbpSevice(Service service) {
        this.abpSevice = service;
    }

    public Planabonnement abpSevice(Service service) {
        this.setAbpSevice(service);
        return this;
    }

    public Referentiel getAbptype() {
        return this.abptype;
    }

    public void setAbptype(Referentiel referentiel) {
        this.abptype = referentiel;
    }

    public Planabonnement abptype(Referentiel referentiel) {
        this.setAbptype(referentiel);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Planabonnement)) {
            return false;
        }
        return getId() != null && getId().equals(((Planabonnement) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Planabonnement{" +
            "id=" + getId() +
            ", abpPrix=" + getAbpPrix() +
            ", abpNbrAcces=" + getAbpNbrAcces() +
            "}";
    }
}
