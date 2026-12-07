package ma.enset.beneficiary;

import org.springframework.data.jpa.repository.JpaRepository;

interface BeneficiaryRepository extends JpaRepository<BeneficiaryEntity, String> {}
