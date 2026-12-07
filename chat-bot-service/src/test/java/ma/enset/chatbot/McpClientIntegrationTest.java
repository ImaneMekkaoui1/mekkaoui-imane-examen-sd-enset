package ma.enset.chatbot;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {"eureka.client.enabled=false", "spring.cloud.discovery.enabled=false"})
@EnabledIfEnvironmentVariable(named = "ENS_ET_MCP_BENEFICIARY", matches = "[0-9a-f-]{36}")
class McpClientIntegrationTest {
    @Autowired
    private ToolCallbackProvider provider;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void discoversAndCallsBothServersWithoutLanguageModel() throws Exception {
        String beneficiary = System.getenv("ENS_ET_MCP_BENEFICIARY");
        String transfer = System.getenv("ENS_ET_MCP_TRANSFER");
        Map<String, ToolCallback> tools = Arrays.stream(provider.getToolCallbacks())
                .collect(Collectors.toMap(tool -> tool.getToolDefinition().name(), tool -> tool));
        assertThat(tools.keySet()).containsExactlyInAnyOrder("getAllBeneficiaries", "getBeneficiaryById",
                "getAllTransfers", "getTransferById", "getTransfersByBeneficiary", "getTransfersByStatus");
        assertThat(tools.get("getAllBeneficiaries").call("{}")).contains(beneficiary);
        assertThat(tools.get("getBeneficiaryById").call(json("id", beneficiary))).contains(beneficiary);
        assertThat(tools.get("getAllTransfers").call("{}")).contains(transfer);
        assertThat(tools.get("getTransferById").call(json("id", transfer))).contains(transfer);
        assertThat(tools.get("getTransfersByBeneficiary").call(json("beneficiaryId", beneficiary))).contains(transfer);
        assertThat(tools.get("getTransfersByStatus").call(json("status", "PENDING"))).contains(transfer);
    }

    private String json(String key, String value) throws Exception {
        return mapper.writeValueAsString(Map.of(key, value));
    }
}
