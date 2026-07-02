package freight.atexproject.dtos;

import java.util.List;

public record MatchRequest(
        String rfqText,
        List<SupplierInput> suppliers
) {
    public record SupplierInput(
            String supplierId,
            String text
    ) {}
}