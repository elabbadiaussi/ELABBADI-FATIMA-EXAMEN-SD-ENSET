package ma.enset.beneficiary;

import ma.enset.beneficiary.command.aggregate.BeneficiaryAggregate;
import ma.enset.beneficiary.common.commands.CreateBeneficiaryCommand;
import ma.enset.beneficiary.common.commands.DeleteBeneficiaryCommand;
import ma.enset.beneficiary.common.commands.UpdateBeneficiaryCommand;
import ma.enset.beneficiary.common.enums.PersonType;
import ma.enset.beneficiary.common.events.BeneficiaryCreatedEvent;
import ma.enset.beneficiary.common.events.BeneficiaryDeletedEvent;
import ma.enset.beneficiary.common.events.BeneficiaryUpdatedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BeneficiaryAggregateTest {

    private static final String ID = "b-1";
    private static final String VALID_RIB = "011780000012345678901234";

    private FixtureConfiguration<BeneficiaryAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(BeneficiaryAggregate.class);
    }

    @Test
    void creerBeneficiaireValide_emetBeneficiaryCreatedEvent() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand(ID, "Alami", "Sara", VALID_RIB, PersonType.PHYSIQUE))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new BeneficiaryCreatedEvent(ID, "Alami", "Sara", VALID_RIB, PersonType.PHYSIQUE));
    }

    @Test
    void creerBeneficiaire_ribInvalide_estRejete() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand(ID, "Alami", "Sara", "123ABC", PersonType.PHYSIQUE))
                .expectException(IllegalArgumentException.class)
                .expectNoEvents();
    }

    @Test
    void creerPersonnePhysique_sansPrenom_estRejete() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand(ID, "Alami", "", VALID_RIB, PersonType.PHYSIQUE))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void creerPersonneMorale_sansPrenom_estAccepte() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand(ID, "OCP SA", null, VALID_RIB, PersonType.MORALE))
                .expectEvents(new BeneficiaryCreatedEvent(ID, "OCP SA", null, VALID_RIB, PersonType.MORALE));
    }

    @Test
    void modifierBeneficiaire_emetBeneficiaryUpdatedEvent() {
        fixture.given(new BeneficiaryCreatedEvent(ID, "Alami", "Sara", VALID_RIB, PersonType.PHYSIQUE))
                .when(new UpdateBeneficiaryCommand(ID, "Alami", "Salma", VALID_RIB, PersonType.PHYSIQUE))
                .expectEvents(new BeneficiaryUpdatedEvent(ID, "Alami", "Salma", VALID_RIB, PersonType.PHYSIQUE));
    }

    @Test
    void supprimerBeneficiaire_emetBeneficiaryDeletedEvent() {
        fixture.given(new BeneficiaryCreatedEvent(ID, "Alami", "Sara", VALID_RIB, PersonType.PHYSIQUE))
                .when(new DeleteBeneficiaryCommand(ID))
                .expectEvents(new BeneficiaryDeletedEvent(ID));
    }
}
