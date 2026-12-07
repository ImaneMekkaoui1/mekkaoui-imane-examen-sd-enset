package ma.enset.beneficiary;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import ma.enset.common.BeneficiaryView;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/beneficiaries")
class BeneficiaryQueryController {
    private final BeneficiaryReadService reads;

    BeneficiaryQueryController(BeneficiaryReadService reads) {
        this.reads = reads;
    }

    @GetMapping
    CompletableFuture<List<BeneficiaryView>> all() {
        return reads.all();
    }

    @GetMapping("/{id}")
    CompletableFuture<ResponseEntity<BeneficiaryView>> byId(@PathVariable String id) {
        return reads.byId(id).thenApply(ResponseEntity::of);
    }
}
