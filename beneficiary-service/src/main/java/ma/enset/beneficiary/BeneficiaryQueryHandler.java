package ma.enset.beneficiary;

import ma.enset.common.BeneficiaryView;
import ma.enset.common.GetBeneficiaryByIdQuery;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
class BeneficiaryQueryHandler {
    private final BeneficiaryRepository repository;

    BeneficiaryQueryHandler(BeneficiaryRepository repository) {
        this.repository = repository;
    }

    @QueryHandler
    public BeneficiaryList handle(GetAllBeneficiariesQuery query) {
        return new BeneficiaryList(repository.findAll(Sort.by("lastName", "firstName", "id"))
                .stream().map(BeneficiaryEntity::view).toList());
    }

    @QueryHandler
    public BeneficiaryView handle(GetBeneficiaryByIdQuery query) {
        return repository.findById(query.id()).map(BeneficiaryEntity::view).orElse(null);
    }
}
