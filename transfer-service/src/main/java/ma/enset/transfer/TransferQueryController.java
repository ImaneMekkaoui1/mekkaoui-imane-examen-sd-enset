package ma.enset.transfer;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
class TransferQueryController {
    private final TransferReadService reads;

    TransferQueryController(TransferReadService reads) {
        this.reads = reads;
    }

    @GetMapping
    CompletableFuture<List<TransferView>> all() {
        return reads.all();
    }

    @GetMapping("/{id}")
    CompletableFuture<ResponseEntity<TransferView>> byId(@PathVariable String id) {
        return reads.byId(id).thenApply(ResponseEntity::of);
    }

    @GetMapping("/beneficiary/{beneficiaryId}")
    CompletableFuture<List<TransferView>> byBeneficiary(@PathVariable String beneficiaryId) {
        return reads.byBeneficiary(beneficiaryId);
    }

    @GetMapping("/status/{status}")
    CompletableFuture<List<TransferView>> byStatus(@PathVariable TransferStatus status) {
        return reads.byStatus(status);
    }
}
