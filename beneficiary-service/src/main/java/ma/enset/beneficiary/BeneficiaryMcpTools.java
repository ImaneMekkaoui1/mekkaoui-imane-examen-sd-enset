package ma.enset.beneficiary;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import ma.enset.common.BeneficiaryView;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

@Component
class BeneficiaryMcpTools {
    private final BeneficiaryReadService reads;

    BeneficiaryMcpTools(BeneficiaryReadService reads) {
        this.reads = reads;
    }

    @Bean
    ToolCallbackProvider beneficiaryToolCallbacks() {
        return MethodToolCallbackProvider.builder().toolObjects(this).build();
    }

    @Tool(description = "Lister les bénéficiaires avec leurs identifiants.")
    public List<BeneficiaryView> getAllBeneficiaries() {
        return reads.all().orTimeout(5, TimeUnit.SECONDS).join();
    }

    @Tool(description = "Consulter un bénéficiaire à partir de son identifiant.")
    public Optional<BeneficiaryView> getBeneficiaryById(@ToolParam(description = "Identifiant du bénéficiaire") String id) {
        return reads.byId(id).orTimeout(5, TimeUnit.SECONDS).join();
    }
}
