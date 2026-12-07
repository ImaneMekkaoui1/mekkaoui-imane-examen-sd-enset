package ma.enset.beneficiary;

import java.net.URI;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import ma.enset.common.PersonType;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/beneficiaries")
class BeneficiaryCommandController {
    private final CommandGateway gateway;

    BeneficiaryCommandController(CommandGateway gateway) {
        this.gateway = gateway;
    }

    record CreateRequest(String firstName, String lastName, String rib, PersonType personType) {}

    @PostMapping
    CompletableFuture<ResponseEntity<Map<String, String>>> create(@RequestBody CreateRequest request) {
        String id = UUID.randomUUID().toString();
        var command = new CreateBeneficiaryCommand(id, request.firstName(), request.lastName(), request.rib(), request.personType());
        return gateway.send(command).thenApply(result -> ResponseEntity.accepted()
                .location(URI.create("/api/beneficiaries/" + id)).body(Map.of("id", id)));
    }
}
