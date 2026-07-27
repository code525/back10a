package freight.atexproject.dtos;

import lombok.Builder;

@Builder
public record AcceptanceRateDTO(
        long accepted,
        long rejected,
        long withdrawn,
        double acceptanceRatePercent
) {}