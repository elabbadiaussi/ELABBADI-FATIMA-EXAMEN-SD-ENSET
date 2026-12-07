package ma.enset.transfer;

import ma.enset.transfer.command.aggregate.TransferAggregate;
import ma.enset.transfer.common.commands.CancelTransferCommand;
import ma.enset.transfer.common.commands.CreateTransferCommand;
import ma.enset.transfer.common.commands.ExecuteTransferCommand;
import ma.enset.transfer.common.commands.RejectTransferCommand;
import ma.enset.transfer.common.enums.TransferStatus;
import ma.enset.transfer.common.enums.TransferType;
import ma.enset.transfer.common.events.TransferCreatedEvent;
import ma.enset.transfer.common.events.TransferStatusChangedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

class TransferAggregateTest {

    private static final String ID = "t-1";
    private static final String BEN = "b-1";
    private static final String RIB = "011780000012345678901234";
    private static final LocalDateTime DATE = LocalDateTime.of(2026, 12, 7, 10, 0);

    private FixtureConfiguration<TransferAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(TransferAggregate.class);
    }

    private CreateTransferCommand create(String amount, TransferType type) {
        return new CreateTransferCommand(ID, BEN, RIB, new BigDecimal(amount), "Loyer", DATE, type);
    }

    private TransferCreatedEvent created(String amount, TransferType type) {
        return new TransferCreatedEvent(ID, BEN, RIB, new BigDecimal(amount), "Loyer", DATE, type, TransferStatus.PENDING);
    }

    // ---------- Creation ----------

    @Test
    void creerVirementNormalValide_etatPending() {
        fixture.givenNoPriorActivity()
                .when(create("1500", TransferType.NORMAL))
                .expectSuccessfulHandlerExecution()
                .expectEvents(created("1500", TransferType.NORMAL));
    }

    @Test
    void montantEgalA100_estRejete() {
        fixture.givenNoPriorActivity()
                .when(create("100", TransferType.NORMAL))
                .expectException(IllegalArgumentException.class)
                .expectNoEvents();
    }

    @Test
    void montantInferieurA100_estRejete() {
        fixture.givenNoPriorActivity()
                .when(create("50", TransferType.NORMAL))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void soldeInsuffisant_estRejete() {
        fixture.givenNoPriorActivity()
                .when(create("60000", TransferType.NORMAL))
                .expectException(IllegalArgumentException.class)
                .expectExceptionMessage("Solde insuffisant pour effectuer le virement de 60000 DH");
    }

    @Test
    void virementInstantane_estExecuteImmediatement() {
        fixture.givenNoPriorActivity()
                .when(create("500", TransferType.INSTANTANE))
                .expectEvents(created("500", TransferType.INSTANTANE),
                        new TransferStatusChangedEvent(ID, TransferStatus.PENDING, TransferStatus.EXECUTED,
                                "Virement instantane execute immediatement"));
    }

    // ---------- Transitions autorisees ----------

    @Test
    void pending_vers_executed() {
        fixture.given(created("1500", TransferType.NORMAL))
                .when(new ExecuteTransferCommand(ID))
                .expectEvents(new TransferStatusChangedEvent(ID, TransferStatus.PENDING, TransferStatus.EXECUTED, "Virement execute"));
    }

    @Test
    void pending_vers_rejected() {
        fixture.given(created("1500", TransferType.NORMAL))
                .when(new RejectTransferCommand(ID, "Fraude suspectee"))
                .expectEvents(new TransferStatusChangedEvent(ID, TransferStatus.PENDING, TransferStatus.REJECTED, "Fraude suspectee"));
    }

    @Test
    void pending_vers_canceled() {
        fixture.given(created("1500", TransferType.NORMAL))
                .when(new CancelTransferCommand(ID))
                .expectEvents(new TransferStatusChangedEvent(ID, TransferStatus.PENDING, TransferStatus.CANCELED, "Virement annule par le client"));
    }

    // ---------- Transitions interdites ----------

    @Test
    void executed_vers_canceled_interdit() {
        fixture.given(created("1500", TransferType.NORMAL),
                        new TransferStatusChangedEvent(ID, TransferStatus.PENDING, TransferStatus.EXECUTED, "ok"))
                .when(new CancelTransferCommand(ID))
                .expectException(IllegalStateException.class)
                .expectNoEvents();
    }

    @Test
    void canceled_vers_executed_interdit() {
        fixture.given(created("1500", TransferType.NORMAL),
                        new TransferStatusChangedEvent(ID, TransferStatus.PENDING, TransferStatus.CANCELED, "ok"))
                .when(new ExecuteTransferCommand(ID))
                .expectException(IllegalStateException.class);
    }

    @Test
    void rejected_vers_executed_interdit() {
        fixture.given(created("1500", TransferType.NORMAL),
                        new TransferStatusChangedEvent(ID, TransferStatus.PENDING, TransferStatus.REJECTED, "ko"))
                .when(new ExecuteTransferCommand(ID))
                .expectException(IllegalStateException.class);
    }
}
