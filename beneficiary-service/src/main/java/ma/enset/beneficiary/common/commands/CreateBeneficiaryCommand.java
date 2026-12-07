package ma.enset.beneficiary.common.commands;

import ma.enset.beneficiary.common.enums.PersonType;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record CreateBeneficiaryCommand(
        @TargetAggregateIdentifier String id,
        String nom,
        String prenom,
        String rib,
        PersonType type) {
}
