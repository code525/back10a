package freight.atexproject.dtos;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record FinancialVolumeDTO(String currency, BigDecimal totalVolume) {}