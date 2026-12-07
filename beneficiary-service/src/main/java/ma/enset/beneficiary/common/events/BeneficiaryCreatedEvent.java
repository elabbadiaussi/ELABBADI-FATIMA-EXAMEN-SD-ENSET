package ma.enset.beneficiary.common.events;

import ma.enset.beneficiary.common.enums.PersonType;

public record BeneficiaryCreatedEvent(String id, String nom, String prenom, String rib, PersonType type) {
}
