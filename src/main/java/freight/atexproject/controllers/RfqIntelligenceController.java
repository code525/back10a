package freight.atexproject.controllers;

import freight.atexproject.dtos.ApiResponse;
import freight.atexproject.dtos.RfqAnalysisRequest;
import freight.atexproject.dtos.RfqAnalysisResponse;
import freight.atexproject.service.RfqIntelligenceService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ai/rfq")
public class RfqIntelligenceController {

    private final RfqIntelligenceService rfqIntelligenceService;

    public RfqIntelligenceController(RfqIntelligenceService rfqIntelligenceService) {
        this.rfqIntelligenceService = rfqIntelligenceService;
    }

    @PostMapping("/analyze")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<RfqAnalysisResponse>> analyze(@RequestBody RfqAnalysisRequest request) {
        RfqAnalysisResponse response = rfqIntelligenceService.analyze(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}