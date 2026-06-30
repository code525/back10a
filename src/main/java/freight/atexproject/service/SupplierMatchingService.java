package freight.atexproject.service;

import freight.atexproject.dtos.SupplierMatchResult;

import java.util.List;
import java.util.UUID;

public interface SupplierMatchingService {

    List<SupplierMatchResult> matchForRfq(UUID rfqId);

}