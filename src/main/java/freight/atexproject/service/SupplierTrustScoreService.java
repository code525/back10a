package freight.atexproject.service;

import freight.atexproject.dtos.SupplierTrustScoreResponse;

import java.util.UUID;

public interface SupplierTrustScoreService {
    SupplierTrustScoreResponse computeTrustScore(UUID supplierId);
}