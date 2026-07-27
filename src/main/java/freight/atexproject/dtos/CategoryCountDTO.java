package freight.atexproject.dtos;

import lombok.Builder;

@Builder
public record CategoryCountDTO(String category, long count) {}