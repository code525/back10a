package freight.atexproject.client;

import freight.atexproject.dtos.MatchRequest;
import freight.atexproject.dtos.SupplierSemanticScore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Component
@Slf4j
public class MatchingServiceClient {

    private final RestTemplate restTemplate;
    private final String matchingServiceUrl;

    public MatchingServiceClient(
            RestTemplate restTemplate,
            @Value("${matching.service.url}") String matchingServiceUrl
    ) {
        this.restTemplate      = restTemplate;
        this.matchingServiceUrl = matchingServiceUrl;
    }

    public List<SupplierSemanticScore> getSemanticScores(MatchRequest request) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<MatchRequest> entity = new HttpEntity<>(request, headers);

            ResponseEntity<List<SupplierSemanticScore>> response = restTemplate.exchange(
                    matchingServiceUrl + "/match",
                    HttpMethod.POST,
                    entity,
                    new ParameterizedTypeReference<>() {}
            );

            return response.getBody() != null ? response.getBody() : List.of();

        } catch (Exception e) {
            log.error("Matching service unavailable, semantic scores set to 0: {}", e.getMessage());
            return List.of();
        }
    }
}