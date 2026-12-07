package ma.enset.transfer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.net.URI;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
class TransferCommandController {
    private final CommandGateway gateway;

    TransferCommandController(CommandGateway gateway) {
        this.gateway = gateway;
    }

    record CreateRequest(String beneficiaryId, String sourceAccountRib, BigDecimal amount,
                         String description, LocalDate date, TransferType transferType) {}

    @PostMapping
    CompletableFuture<ResponseEntity<Map<String, String>>> create(@RequestBody CreateRequest request) {
        String id = UUID.randomUUID().toString();
        return send(id, new CreateTransferCommand(id, request.beneficiaryId(), request.sourceAccountRib(),
                request.amount(), request.description(), request.date(), request.transferType()));
    }

    @PostMapping("/{id}/execute")
    CompletableFuture<ResponseEntity<Map<String, String>>> execute(@PathVariable String id) {
        return send(id, new ExecuteTransferCommand(id));
    }

    @PostMapping("/{id}/reject")
    CompletableFuture<ResponseEntity<Map<String, String>>> reject(@PathVariable String id) {
        return send(id, new RejectTransferCommand(id));
    }

    @PostMapping("/{id}/cancel")
    CompletableFuture<ResponseEntity<Map<String, String>>> cancel(@PathVariable String id) {
        return send(id, new CancelTransferCommand(id));
    }

    private CompletableFuture<ResponseEntity<Map<String, String>>> send(String id, Object command) {
        return gateway.send(command).thenApply(result -> ResponseEntity.accepted()
                .location(URI.create("/api/transfers/" + id)).body(Map.of("id", id)));
    }
}
