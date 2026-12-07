package ma.enset.transfer;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

@Component
class TransferMcpTools {
    private final TransferReadService reads;

    TransferMcpTools(TransferReadService reads) {
        this.reads = reads;
    }

    @Bean
    ToolCallbackProvider transferToolCallbacks() {
        return MethodToolCallbackProvider.builder().toolObjects(this).build();
    }

    @Tool(description = "Lister tous les virements.")
    public List<TransferView> getAllTransfers() {
        return reads.all().orTimeout(5, TimeUnit.SECONDS).join();
    }

    @Tool(description = "Consulter un virement par son identifiant.")
    public Optional<TransferView> getTransferById(@ToolParam(description = "Identifiant du virement") String id) {
        return reads.byId(id).orTimeout(5, TimeUnit.SECONDS).join();
    }

    @Tool(description = "Lister les virements associés au bénéficiaire indiqué.")
    public List<TransferView> getTransfersByBeneficiary(
            @ToolParam(description = "Identifiant du bénéficiaire") String beneficiaryId) {
        return reads.byBeneficiary(beneficiaryId).orTimeout(5, TimeUnit.SECONDS).join();
    }

    @Tool(description = "Lister les virements d’un état donné.")
    public List<TransferView> getTransfersByStatus(
            @ToolParam(description = "PENDING, EXECUTED, REJECTED ou CANCELED") TransferStatus status) {
        return reads.byStatus(status).orTimeout(5, TimeUnit.SECONDS).join();
    }
}
