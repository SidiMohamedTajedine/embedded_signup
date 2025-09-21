package com.example.myproject.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.io.Serializable;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A Abonnement.
 */
@Entity
@Table(name = "abonnement")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Abonnement implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @Column(name = "abo_statut")
    private String aboStatut;

    @Column(name = "abo_compteur")
    private Integer aboCompteur;

    @Column(name = "sms_price")
    private Integer smsPrice;

    @Column(name = "whatsapp_price")
    private Integer whatsappPrice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "api", "planabonnement", "utilisateur" }, allowSetters = true)
    private Application application;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "extuser", "groupes", "otpusers" }, allowSetters = true)
    private ExtendedUser aboUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "abpSevice", "abptype" }, allowSetters = true)
    private Planabonnement aboPlan;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public Abonnement id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAboStatut() {
        return this.aboStatut;
    }

    public Abonnement aboStatut(String aboStatut) {
        this.setAboStatut(aboStatut);
        return this;
    }

    public void setAboStatut(String aboStatut) {
        this.aboStatut = aboStatut;
    }

    public Integer getAboCompteur() {
        return this.aboCompteur;
    }

    public Abonnement aboCompteur(Integer aboCompteur) {
        this.setAboCompteur(aboCompteur);
        return this;
    }

    public Integer getSmsPrice() {
        return smsPrice;
    }

    public void setSmsPrice(Integer smsPrice) {
        this.smsPrice = smsPrice;
    }

    public Integer getWhatsappPrice() {
        return whatsappPrice;
    }

    public void setWhatsappPrice(Integer whatsappPrice) {
        this.whatsappPrice = whatsappPrice;
    }

    public void setAboCompteur(Integer aboCompteur) {
        this.aboCompteur = aboCompteur;
    }

    public Application getApplication() {
        return this.application;
    }

    public void setApplication(Application application) {
        this.application = application;
    }

    public Abonnement application(Application application) {
        this.setApplication(application);
        return this;
    }

    public ExtendedUser getAboUser() {
        return this.aboUser;
    }

    public void setAboUser(ExtendedUser extendedUser) {
        this.aboUser = extendedUser;
    }

    public Abonnement aboUser(ExtendedUser extendedUser) {
        this.setAboUser(extendedUser);
        return this;
    }

    public Planabonnement getAboPlan() {
        return this.aboPlan;
    }

    public void setAboPlan(Planabonnement planabonnement) {
        this.aboPlan = planabonnement;
    }

    public Abonnement aboPlan(Planabonnement planabonnement) {
        this.setAboPlan(planabonnement);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Abonnement)) {
            return false;
        }
        return getId() != null && getId().equals(((Abonnement) o).getId());
    }

    public void decrementCompteur(int segments) {
        if (segments < 0) {
            throw new IllegalArgumentException("Le nombre de segments à décrémenter doit être positif.");
        }
        if (aboCompteur == null || aboCompteur < segments) {
            throw new IllegalArgumentException("Compteur insuffisant pour décrémenter de " + segments + " segments.");
        }
        this.aboCompteur -= segments;
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Abonnement{" +
            "id=" + getId() +
            ", aboStatut='" + getAboStatut() + "'" +
            ", aboCompteur=" + getAboCompteur() +
            "}";
    }
}
