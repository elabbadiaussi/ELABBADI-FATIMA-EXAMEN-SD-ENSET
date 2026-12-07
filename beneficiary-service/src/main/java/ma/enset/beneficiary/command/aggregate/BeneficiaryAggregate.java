package ma.enset.beneficiary.command.aggregate;

import ma.enset.beneficiary.common.commands.CreateBeneficiaryCommand;
import ma.enset.beneficiary.common.commands.DeleteBeneficiaryCommand;
import ma.enset.beneficiary.common.commands.UpdateBeneficiaryCommand;
import ma.enset.beneficiary.common.enums.PersonType;
import ma.enset.beneficiary.common.events.BeneficiaryCreatedEvent;
import ma.enset.beneficiary.common.events.BeneficiaryDeletedEvent;
import ma.enset.beneficiary.common.events.BeneficiaryUpdatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;
import static org.axonframework.modelling.command.AggregateLifecycle.markDeleted;

@Aggregate
public class BeneficiaryAggregate {

    @AggregateIdentifier
    private String beneficiaryId;
    private String nom;
    private String prenom;
    private String rib;
    private PersonType type;

    /** Constructeur requis par Axon (reconstruction depuis l'Event Store). */
    public BeneficiaryAggregate() {
    }

    // ===================== Command Handlers (decisions + regles metier) =====================

    @CommandHandler
    public BeneficiaryAggregate(CreateBeneficiaryCommand cmd) {
        validate(cmd.nom(), cmd.prenom(), cmd.rib(), cmd.type());
        apply(new BeneficiaryCreatedEvent(cmd.id(), cmd.nom(), cmd.prenom(), cmd.rib(), cmd.type()));
    }

    @CommandHandler
    public void handle(UpdateBeneficiaryCommand cmd) {
        validate(cmd.nom(), cmd.prenom(), cmd.rib(), cmd.type());
        apply(new BeneficiaryUpdatedEvent(cmd.id(), cmd.nom(), cmd.prenom(), cmd.rib(), cmd.type()));
    }

    @CommandHandler
    public void handle(DeleteBeneficiaryCommand cmd) {
        apply(new BeneficiaryDeletedEvent(cmd.id()));
    }

    // ===================== Event Sourcing Handlers (mise a jour de l'etat) =====================

    @EventSourcingHandler
    public void on(BeneficiaryCreatedEvent event) {
        this.beneficiaryId = event.id();
        this.nom = event.nom();
        this.prenom = event.prenom();
        this.rib = event.rib();
        this.type = event.type();
    }

    @EventSourcingHandler
    public void on(BeneficiaryUpdatedEvent event) {
        this.nom = event.nom();
        this.prenom = event.prenom();
        this.rib = event.rib();
        this.type = event.type();
    }

    @EventSourcingHandler
    public void on(BeneficiaryDeletedEvent event) {
        markDeleted();
    }

    // ===================== Regles metier =====================

    private void validate(String nom, String prenom, String rib, PersonType type) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom est obligatoire");
        }
        if (type == null) {
            throw new IllegalArgumentException("Le type de personne est obligatoire (PHYSIQUE ou MORALE)");
        }
        if (type == PersonType.PHYSIQUE && (prenom == null || prenom.isBlank())) {
            throw new IllegalArgumentException("Le prenom est obligatoire pour une personne physique");
        }
        if (!isRibValid(rib)) {
            throw new IllegalArgumentException("RIB invalide : " + rib + " (24 chiffres attendus)");
        }
    }

    /**
     * Simulation (POC) de l'appel au service REST externe de validation du RIB.
     * Un RIB marocain est compose de 24 chiffres.
     */
    private boolean isRibValid(String rib) {
        return rib != null && rib.matches("\\d{24}") && !rib.matches("0{24}");
    }
}
