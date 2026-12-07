package ma.enset.transfer.query.repository;

import ma.enset.transfer.common.enums.TransferStatus;
import ma.enset.transfer.query.entity.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransferRepository extends JpaRepository<Transfer, String> {
    List<Transfer> findByStatus(TransferStatus status);
    List<Transfer> findByBeneficiaryId(String beneficiaryId);
}
