package freight.atexproject.dtos;

import lombok.Builder;

@Builder
public record MonthCountDTO(String month, long count) {}