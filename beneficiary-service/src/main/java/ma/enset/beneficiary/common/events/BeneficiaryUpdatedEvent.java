package ma.enset.beneficiary.common.events;

import ma.enset.beneficiary.common.enums.PersonType;

public record BeneficiaryUpdatedEvent(String id, String nom, String prenom, String rib, PersonType type) {
}
