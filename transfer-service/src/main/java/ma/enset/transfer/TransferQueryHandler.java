package ma.enset.transfer;

import org.axonframework.queryhandling.QueryHandler;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
class TransferQueryHandler {
    private static final Sort ORDER = Sort.by(Sort.Order.desc("date"), Sort.Order.asc("id"));
    private final TransferRepository repository;

    TransferQueryHandler(TransferRepository repository) {
        this.repository = repository;
    }

    @QueryHandler
    public TransferList handle(GetAllTransfersQuery query) {
        return new TransferList(repository.findAll(ORDER).stream().map(TransferEntity::view).toList());
    }

    @QueryHandler
    public TransferView handle(GetTransferByIdQuery query) {
        return repository.findById(query.id()).map(TransferEntity::view).orElse(null);
    }

    @QueryHandler
    public TransferList handle(GetTransfersByBeneficiaryQuery query) {
        return new TransferList(repository.findByBeneficiaryId(query.beneficiaryId(), ORDER).stream().map(TransferEntity::view).toList());
    }

    @QueryHandler
    public TransferList handle(GetTransfersByStatusQuery query) {
        return new TransferList(repository.findByStatus(query.status(), ORDER).stream().map(TransferEntity::view).toList());
    }
}
