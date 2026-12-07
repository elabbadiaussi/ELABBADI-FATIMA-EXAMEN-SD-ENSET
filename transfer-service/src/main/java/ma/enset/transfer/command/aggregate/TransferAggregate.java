package ma.enset.transfer.command.aggregate;

import ma.enset.transfer.common.commands.CancelTransferCommand;
import ma.enset.transfer.common.commands.CreateTransferCommand;
import ma.enset.transfer.common.commands.ExecuteTransferCommand;
import ma.enset.transfer.common.commands.RejectTransferCommand;
import ma.enset.transfer.common.enums.TransferStatus;
import ma.enset.transfer.common.enums.TransferType;
import ma.enset.transfer.common.events.TransferCreatedEvent;
import ma.enset.transfer.common.events.TransferStatusChangedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class TransferAggregate {

    /** Montant minimum : le montant doit etre strictement superieur a 100 DH. */
    public static final BigDecimal MIN_AMOUNT = new BigDecimal("100");
    /** Solde simule du compte source (POC). */
    public static final BigDecimal SIMULATED_BALANCE = new BigDecimal("50000");

    @AggregateIdentifier
    private String transferId;
    private String beneficiaryId;
    private String sourceRib;
    private BigDecimal amount;
    private String description;
    private LocalDateTime date;
    private TransferType type;
    private TransferStatus status;

    public TransferAggregate() {
    }

    // ===================== Command Handlers =====================

    @CommandHandler
    public TransferAggregate(CreateTransferCommand cmd) {
        if (cmd.beneficiaryId() == null || cmd.beneficiaryId().isBlank()) {
            throw new IllegalArgumentException("L'identifiant du beneficiaire est obligatoire");
        }
        if (cmd.sourceRib() == null || !cmd.sourceRib().matches("\\d{24}")) {
            throw new IllegalArgumentException("RIB du compte debite invalide (24 chiffres attendus)");
        }
        if (cmd.amount() == null || cmd.amount().compareTo(MIN_AMOUNT) <= 0) {
            throw new IllegalArgumentException("Le montant doit etre strictement superieur a 100 DH");
        }
        if (!checkBalance(cmd.sourceRib(), cmd.amount())) {
            throw new IllegalArgumentException("Solde insuffisant pour effectuer le virement de " + cmd.amount() + " DH");
        }
        TransferType type = cmd.type() == null ? TransferType.NORMAL : cmd.type();

        apply(new TransferCreatedEvent(cmd.id(), cmd.beneficiaryId(), cmd.sourceRib(), cmd.amount(),
                cmd.description(), cmd.date(), type, TransferStatus.PENDING));

        // Un virement instantane est execute immediatement
        if (type == TransferType.INSTANTANE) {
            apply(new TransferStatusChangedEvent(cmd.id(), TransferStatus.PENDING, TransferStatus.EXECUTED,
                    "Virement instantane execute immediatement"));
        }
    }

    @CommandHandler
    public void handle(ExecuteTransferCommand cmd) {
        changeStatus(TransferStatus.EXECUTED, "Virement execute");
    }

    @CommandHandler
    public void handle(RejectTransferCommand cmd) {
        changeStatus(TransferStatus.REJECTED, cmd.reason() == null ? "Virement rejete" : cmd.reason());
    }

    @CommandHandler
    public void handle(CancelTransferCommand cmd) {
        changeStatus(TransferStatus.CANCELED, "Virement annule par le client");
    }

    private void changeStatus(TransferStatus target, String reason) {
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Transition interdite : " + status + " -> " + target);
        }
        apply(new TransferStatusChangedEvent(transferId, status, target, reason));
    }

    // ===================== Event Sourcing Handlers =====================

    @EventSourcingHandler
    public void on(TransferCreatedEvent e) {
        this.transferId = e.id();
        this.beneficiaryId = e.beneficiaryId();
        this.sourceRib = e.sourceRib();
        this.amount = e.amount();
        this.description = e.description();
        this.date = e.date();
        this.type = e.type();
        this.status = e.status();
    }

    @EventSourcingHandler
    public void on(TransferStatusChangedEvent e) {
        this.status = e.newStatus();
    }

    // ===================== Regles metier =====================

    /**
     * Simulation (POC) de l'appel au service de consultation du solde du compte source.
     */
    private boolean checkBalance(String rib, BigDecimal amount) {
        return SIMULATED_BALANCE.compareTo(amount) >= 0;
    }
}
