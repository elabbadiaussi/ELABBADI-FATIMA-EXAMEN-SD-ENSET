package ma.enset.transfer.common.queries;

import ma.enset.transfer.common.enums.TransferStatus;

/** status : filtre optionnel (null = tous les virements). */
public record GetAllTransfersQuery(TransferStatus status) {
}
