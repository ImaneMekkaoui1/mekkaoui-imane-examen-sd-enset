package ma.enset.chatbot;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/chat")
class ChatController {
    private static final Logger LOG = LoggerFactory.getLogger(ChatController.class);
    private static final String INSTRUCTIONS = """
            Tu choisis et appelles l’outil MCP qui répond à la demande bancaire de consultation.
            Pour la liste de bénéficiaires, utilise getAllBeneficiaries.
            Pour le détail du bénéficiaire sélectionné, utilise getBeneficiaryById.
            Pour ses virements associés, utilise getTransfersByBeneficiary.
            Pour les virements en attente ou exécutés, utilise getTransfersByStatus avec PENDING ou EXECUTED.
            Copie l’identifiant du bénéficiaire sélectionné tel quel lorsqu’il est requis.
            Si un identifiant nécessaire manque, ou si la demande porte sur une écriture, n’appelle aucun outil.
            """;
    private final ChatClient chat;
    private final ToolCallbackProvider tools;
    private final ObjectMapper mapper;

    ChatController(ChatClient.Builder builder, ToolCallbackProvider tools, ObjectMapper mapper) {
        this.chat = builder.defaultSystem(INSTRUCTIONS).build();
        this.tools = tools;
        this.mapper = mapper;
    }

    record Question(@NotBlank @Size(max = 2000) String message,
                    @Pattern(regexp = "[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}") String beneficiaryId) {}
    record Answer(String answer, List<String> tools) {}

    @PostMapping
    Answer answer(@RequestBody @Valid Question question) {
        var results = new ConsultationResults(mapper);
        try {
            String message = question.beneficiaryId() == null ? question.message()
                    : "Identifiant du bénéficiaire sélectionné = " + question.beneficiaryId() + "\n" + question.message();
            var callbacks = Arrays.stream(tools.getToolCallbacks())
                    .collect(Collectors.toMap(tool -> tool.getToolDefinition().name(), tool -> tool));
            var options = OllamaChatOptions.builder().internalToolExecutionEnabled(false).build();
            var response = chat.prompt().user(message).options(options)
                    .toolCallbacks(List.copyOf(callbacks.values())).call().chatResponse();
            if (response != null && response.getResult() != null) {
                for (var call : response.getResult().getOutput().getToolCalls()) {
                    ToolCallback tool = callbacks.get(call.name());
                    if (tool != null) {
                        results.accept(call.name(), tool.call(call.arguments()));
                    }
                }
            }
            if (!results.tools().isEmpty()) {
                LOG.info("Consultation MCP terminée via {}", results.tools());
            }
            return new Answer(results.reply(), results.tools());
        } catch (RuntimeException error) {
            LOG.warn("Consultation indisponible. Type d’erreur {}", error.getClass().getSimpleName());
            if (LOG.isDebugEnabled()) {
                LOG.debug("Échec de la consultation MCP", error);
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Le modèle ou les outils MCP sont indisponibles.");
        }
    }
}
