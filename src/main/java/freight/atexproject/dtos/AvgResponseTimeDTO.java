package freight.atexproject.dtos;

import lombok.Builder;

@Builder
public record AvgResponseTimeDTO(
        double avgResponseDays,
        long sampleSize
) {}