package ma.enset.chatbot.web;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/chat")
public class ChatController {

    private static final String SYSTEM_PROMPT = """
            Tu es l'assistant virtuel d'une banque marocaine.
            Tu aides le client a consulter ses beneficiaires et ses virements.
            Utilise TOUJOURS les outils disponibles pour obtenir les donnees : n'invente jamais de donnees.
            Les montants sont en dirhams (DH). Reponds en francais, de maniere claire et concise.
            Tu n'as acces qu'en lecture : tu ne peux pas creer, modifier ou annuler un virement.
            """;

    private final ChatClient chatClient;
    private final ToolCallbackProvider tools;

    public ChatController(ChatClient.Builder builder, ToolCallbackProvider tools) {
        this.tools = tools;
        this.chatClient = builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultToolCallbacks(tools)
                .build();
    }

    public record ChatRequest(String question) {
    }

    @GetMapping("/ask")
    public Map<String, String> ask(@RequestParam String question) {
        String answer = chatClient.prompt().user(question).call().content();
        return Map.of("question", question, "answer", answer);
    }

    @PostMapping("/ask")
    public Map<String, String> askPost(@RequestBody ChatRequest request) {
        return ask(request.question());
    }

    /** Liste des outils MCP decouverts aupres des services metier. */
    @GetMapping("/tools")
    public List<Map<String, String>> tools() {
        return Arrays.stream(tools.getToolCallbacks())
                .map(t -> Map.of("name", t.getToolDefinition().name(),
                        "description", t.getToolDefinition().description()))
                .toList();
    }
}
