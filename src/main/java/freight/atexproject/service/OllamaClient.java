package freight.atexproject.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import freight.atexproject.exceptions.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/*
  Client vers Ollama (LLM local, gratuit, sans clé API).
  Pré-requis pour que ça fonctionne :
    1. Ollama installé et lancé : `ollama serve`
    2. Modèle téléchargé une fois : `ollama pull llama3`
  Ollama expose une API REST locale sur http://localhost:11434 par défaut.
  Le paramètre "format": "json" force le modèle à répondre en JSON valide,
  évitant d'avoir à parser du texte libre autour de la réponse.
*/
@Component
public class OllamaClient {

    @Value("${ollama.base-url:http://localhost:11434}")
    private String baseUrl;

    @Value("${ollama.model:llama3.2:1b}")
    private String model;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public JsonNode generateJson(String prompt) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> options = Map.of(
                "num_thread", 4,
                "num_predict", 512,
                "num_ctx", 2048,
                "temperature", 0.2,
                "top_p", 0.8
        );

        Map<String, Object> body = Map.of(
                "model", model,
                "prompt", prompt,
                "format", "json",
                "stream", false,
                "keep_alive", "30m",
                "options", options
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.postForObject(
                    baseUrl + "/api/generate", request, Map.class
            );
            String jsonText = (String) response.get("response");
            System.out.println("========== OLLAMA RESPONSE ==========");
            System.out.println(jsonText);
            System.out.println("=====================================");
            return objectMapper.readTree(jsonText);
        } catch (Exception e) {
            throw new BusinessException(
                    "L'agent IA (Ollama) est indisponible. Vérifiez qu'Ollama est lancé " +
                            "(commande : ollama serve) et que le modèle est installé " +
                            "(commande : ollama pull " + model + "). Détail technique : " + e.getMessage()
            );
        }
    }
}