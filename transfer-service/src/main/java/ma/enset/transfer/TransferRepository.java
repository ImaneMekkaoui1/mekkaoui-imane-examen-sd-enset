package ma.enset.transfer;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

interface TransferRepository extends JpaRepository<TransferEntity, String> {
    List<TransferEntity> findByBeneficiaryId(String beneficiaryId, Sort sort);

    List<TransferEntity> findByStatus(TransferStatus status, Sort sort);
}
