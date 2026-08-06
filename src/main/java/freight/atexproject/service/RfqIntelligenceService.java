package freight.atexproject.service;

import com.fasterxml.jackson.databind.JsonNode;
import freight.atexproject.dtos.RfqAnalysisRequest;
import freight.atexproject.dtos.RfqAnalysisResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RfqIntelligenceService {

    private final OllamaClient ollamaClient;

    public RfqIntelligenceService(OllamaClient ollamaClient) {
        this.ollamaClient = ollamaClient;
    }

    public RfqAnalysisResponse analyze(RfqAnalysisRequest request) {

        // --- 1. Détection déterministe des champs manquants (Java pur,
        //         aucun appel au LLM ici — fiabilité garantie) ---
        List<String> missing = new ArrayList<>();
        if (isBlank(request.description()) || wordCount(effectiveDescription(request)) < 8) {
            missing.add("Description précise du besoin");
        }
        if (request.quantity() == null) missing.add("Quantité");
        if (isBlank(request.unitOfMeasure())) missing.add("Unité de mesure");
        if (isBlank(request.destinationCountry())) missing.add("Pays de destination");
        if (isBlank(request.destinationCity())) missing.add("Ville de destination");
        if (isBlank(request.incoterms())) missing.add("Incoterms");
        if (isBlank(request.certifications())) missing.add("Certifications requises");

        int totalFields = 7;
        int completeness = (int) Math.round((totalFields - missing.size()) * 100.0 / totalFields);

        // --- 2. Génération de la suggestion professionnelle via Llama3 ---
        String prompt = buildPrompt(request, missing);
        JsonNode json = ollamaClient.generateJson(prompt);

        RfqAnalysisResponse.RfqSuggestion suggestion = RfqAnalysisResponse.RfqSuggestion.builder()
                .title(textOrNull(json, "title"))
                .description(textOrNull(json, "description"))
                .quantity(textOrNull(json, "quantity"))
                .unitOfMeasure(textOrNull(json, "unitOfMeasure"))
                .destinationCountry(textOrNull(json, "destinationCountry"))
                .destinationCity(textOrNull(json, "destinationCity"))
                .incoterms(textOrNull(json, "incoterms"))
                .certifications(textOrNull(json, "certifications"))
                .desiredDeliveryDate(textOrNull(json, "desiredDeliveryDate"))
                .build();

        return RfqAnalysisResponse.builder()
                .completenessScore(completeness)
                .missingFields(missing)
                .suggestion(suggestion)
                .build();
    }

    private String buildPrompt(RfqAnalysisRequest request, List<String> missing) {
        return """
            Tu es un assistant spécialisé dans la rédaction de demandes de devis (RFQ) B2B professionnelles pour une plateforme de fret international.

            Un acheteur a rédigé cette demande, potentiellement incomplète ou informelle :
            ---
            Titre actuel : %s
            Description actuelle : %s
            Produit : %s (catégorie : %s)
            Quantité déjà indiquée : %s %s
            Destination déjà indiquée : %s, %s
            Incoterms déjà indiqués : %s
            Certifications déjà indiquées : %s
            ---

            Champs actuellement jugés manquants ou insuffisants : %s

            Propose une version professionnelle et complète de cette demande, au format JSON STRICT avec exactement ces clés (utilise une chaîne vide "" si tu ne peux pas raisonnablement déduire une valeur, n'invente jamais une certification ou un incoterm non pertinent pour ce produit) :

            {
              "title": "titre professionnel court",
              "description": "description complète et professionnelle en français, 2-3 phrases",
              "quantity": "valeur numérique suggérée si absente, sinon vide",
              "unitOfMeasure": "ex. MT, KG, PC",
              "destinationCountry": "",
              "destinationCity": "",
              "incoterms": "un des : EXW, FCA, FAS, FOB, CFR, CIF, CPT, CIP, DAP, DPU, DDP",
              "certifications": "certifications standards pertinentes pour ce produit, séparées par des virgules",
              "desiredDeliveryDate": "format YYYY-MM-DD, uniquement si un délai explicite a été mentionné (ex. urgent = +7 jours à partir d'aujourd'hui), sinon vide"
            }

            Réponds UNIQUEMENT avec ce JSON, sans texte avant ou après.
            """.formatted(
                nullToEmpty(request.title()),
                nullToEmpty(effectiveDescription(request)),
                nullToEmpty(request.productName()),
                nullToEmpty(request.productCategory()),
                request.quantity() != null ? request.quantity().toString() : "",
                nullToEmpty(request.unitOfMeasure()),
                nullToEmpty(request.destinationCountry()),
                nullToEmpty(request.destinationCity()),
                nullToEmpty(request.incoterms()),
                nullToEmpty(request.certifications()),
                String.join(", ", missing)
        );
    }

    private String effectiveDescription(RfqAnalysisRequest request) {
        if (request.rawText() != null && !request.rawText().isBlank()) return request.rawText();
        return request.description();
    }

    private boolean isBlank(String s) { return s == null || s.isBlank(); }
    private int wordCount(String s) { return s == null ? 0 : s.trim().split("\\s+").length; }
    private String nullToEmpty(String s) { return s == null ? "" : s; }

    private String textOrNull(JsonNode node, String field) {
        if (node == null || !node.has(field)) return null;
        String value = node.get(field).asText();
        return value.isBlank() ? null : value;
    }
}