package ma.enset.chatbot;

import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

import static org.assertj.core.api.Assertions.assertThat;

class ConsultationResultsTest {
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    private final ConsultationResults results = new ConsultationResults(mapper);

    @Test
    void displaysRealAmountsInDirhamsAndOmitsBankIdentifiers() throws Exception {
        call("getTransfersByStatus", """
                [{"id":"t1","status":"PENDING","transferType":"NORMAL","amount":120.50,
                  "description":"Essai","date":[2026,12,7],"sourceAccountRib":"000000000000000000000011"}]
                """);
        assertThat(results.reply()).contains("120,50 DH", "En attente (PENDING)", "2026-12-07", "ID t1")
                .doesNotContain("000000000000000000000011", "€");
        assertThat(results.tools()).containsExactly("getTransfersByStatus");
    }

    @Test
    void handlesEmptyResultsAndNeverPresentsFullRib() throws Exception {
        call("getBeneficiaryById", "null");
        assertThat(results.reply()).isEqualTo("Aucun résultat pour cette consultation.");
        call("getBeneficiaryById", """
                {"id":"b1","firstName":"Nora","lastName":"Exemple","personType":"PHYSICAL",
                 "rib":"000000000000000000000011"}
                """);
        assertThat(results.reply()).contains("Nora Exemple", "Personne physique")
                .doesNotContain("000000000000000000000011");
    }

    private void call(String name, String json) throws Exception {
        String payload = mapper.writeValueAsString(List.of(Map.of("type", "text", "text", json)));
        results.capture(new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return ToolDefinition.builder().name(name).description(name).inputSchema("{}").build();
            }

            @Override
            public String call(String arguments) {
                return payload;
            }
        }).call("{}");
    }
}
