package freight.atexproject.dtos;

import lombok.Builder;

@Builder
public record NegotiationTrendDTO(String month, long negotiationCount) {}