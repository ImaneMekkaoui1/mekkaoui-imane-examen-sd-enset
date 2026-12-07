package ma.enset.chatbot;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

/** Formate les données d'une consultation sans déléguer les faits au modèle. */
final class ConsultationResults {
    private static final Map<String, String> STATUS = Map.of(
            "PENDING", "En attente", "EXECUTED", "Exécuté", "REJECTED", "Rejeté", "CANCELED", "Annulé");
    private final ObjectMapper mapper;
    private final Map<String, String> beneficiaries = new LinkedHashMap<>();
    private final Map<String, String> transfers = new LinkedHashMap<>();
    private final Set<String> called = new LinkedHashSet<>();

    ConsultationResults(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    ToolCallback capture(ToolCallback delegate) {
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return delegate.getToolDefinition();
            }

            @Override
            public ToolMetadata getToolMetadata() {
                return ToolMetadata.builder().returnDirect(true).build();
            }

            @Override
            public String call(String input) {
                accept(getToolDefinition().name(), delegate.call(input));
                return "Consultation terminée.";
            }
        };
    }

    private void accept(String tool, String content) {
        try {
            for (JsonNode part : mapper.readTree(content)) {
                if (!"text".equals(part.path("type").asText()) || !part.path("text").isTextual()) {
                    throw new IllegalArgumentException("Type de réponse MCP inattendu");
                }
                JsonNode data = mapper.readTree(part.get("text").asText());
                if (data.isArray()) {
                    for (JsonNode item : data) {
                        add(item);
                    }
                } else if (!data.isNull()) {
                    add(data);
                }
            }
            called.add(tool);
        } catch (JsonProcessingException error) {
            throw new IllegalArgumentException("Réponse MCP illisible", error);
        }
    }

    private void add(JsonNode item) throws JsonProcessingException {
        String id = required(item, "id");
        if (item.has("personType")) {
            String type = switch (required(item, "personType")) {
                case "PHYSICAL" -> "Personne physique";
                case "LEGAL" -> "Personne morale";
                default -> throw new IllegalArgumentException("Type de personne inconnu");
            };
            beneficiaries.putIfAbsent(id, "%s %s · %s".formatted(
                    required(item, "firstName"), required(item, "lastName"), type));
        } else {
            BigDecimal amount = new BigDecimal(item.required("amount").asText()).setScale(2, RoundingMode.UNNECESSARY);
            String type = switch (required(item, "transferType")) {
                case "NORMAL" -> "Normal";
                case "INSTANT" -> "Instantané";
                default -> throw new IllegalArgumentException("Type de virement inconnu");
            };
            String state = required(item, "status");
            if (!STATUS.containsKey(state)) {
                throw new IllegalArgumentException("État de virement inconnu");
            }
            transfers.putIfAbsent(id, "%s · %s DH · %s · %s (%s) · %s".formatted(
                    required(item, "description"), amount.toPlainString().replace('.', ','), type,
                    STATUS.get(state), state, mapper.treeToValue(item.required("date"), LocalDate.class)));
        }
    }

    private String required(JsonNode item, String key) {
        JsonNode value = item.required(key);
        if (!value.isTextual() || value.asText().isBlank()) {
            throw new IllegalArgumentException("Champ MCP invalide : " + key);
        }
        return value.asText();
    }

    List<String> tools() {
        return List.copyOf(called);
    }

    String reply() {
        if (called.isEmpty()) {
            return "Aucune donnée consultée. Précisez votre question ou sélectionnez un bénéficiaire.";
        }
        if (beneficiaries.isEmpty() && transfers.isEmpty()) {
            return "Aucun résultat pour cette consultation.";
        }
        var reply = new StringBuilder();
        if (!beneficiaries.isEmpty()) {
            section(reply, "Bénéficiaires", beneficiaries);
        }
        if (!transfers.isEmpty()) {
            section(reply, "Virements", transfers);
        }
        return reply.toString().strip();
    }

    private void section(StringBuilder reply, String title, Map<String, String> items) {
        if (!reply.isEmpty()) {
            reply.append('\n');
        }
        reply.append(title).append(" (").append(items.size()).append(")\n");
        items.forEach((id, label) -> reply.append("• ").append(label).append(" · ID ").append(id).append('\n'));
    }
}
