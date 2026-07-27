package freight.atexproject.dtos;

import lombok.Builder;

@Builder
public record CountryCountDTO(String country, long count) {}