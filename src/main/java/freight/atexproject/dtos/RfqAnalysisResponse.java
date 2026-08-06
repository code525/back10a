//package freight.atexproject.dtos;
//
//import lombok.Builder;
//import java.util.List;
//
//@Builder
//public record RfqAnalysisResponse(
//        int completenessScore,
//        List<String> missingFields,       // labels, pour affichage/badges
//        List<RfqQuestion> questions,       // questions à poser au buyer (vide si prêt à générer)
//        boolean readyForGeneration,        // true seulement quand tous les champs bloquants sont remplis
//        RfqSuggestion suggestion,          // null tant que readyForGeneration == false
//        IncotermSuggestion incotermSuggestion // null tant que readyForGeneration == false
//) {
//    @Builder
//    public record RfqQuestion(
//            String field,     // clé technique, ex. "quantity"
//            String question   // texte affiché au buyer
//    ) {}
//
//    @Builder
//    public record RfqSuggestion(
//            String title,
//            String description,
//            String desiredDeliveryDate
//    ) {}
//
//    @Builder
//    public record IncotermSuggestion(
//            String recommended,
//            String reason,
//            List<String> alternatives
//    ) {}
//}


package freight.atexproject.dtos;

import lombok.Builder;

import java.util.List;

@Builder
public record RfqAnalysisResponse(
        int completenessScore,        // 0-100, calculé en Java, pas par le LLM
        List<String> missingFields,   // calculé en Java, pas par le LLM
        RfqSuggestion suggestion      // généré par Llama3 via Ollama
) {
    @Builder(toBuilder = true)
    public record RfqSuggestion(
            String title,
            String description,
            String quantity,
            String unitOfMeasure,
            String destinationCountry,
            String destinationCity,
            String incoterms,
            String certifications,
            String desiredDeliveryDate
    ) {}
}
