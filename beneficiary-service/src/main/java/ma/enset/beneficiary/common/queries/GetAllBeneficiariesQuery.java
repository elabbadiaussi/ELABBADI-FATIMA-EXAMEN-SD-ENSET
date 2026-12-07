package ma.enset.beneficiary.common.queries;

/** keyword : filtre optionnel sur le nom / prenom (null ou vide = tous). */
public record GetAllBeneficiariesQuery(String keyword) {
}
