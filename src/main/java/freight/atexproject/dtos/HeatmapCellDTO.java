package freight.atexproject.dtos;

import lombok.Builder;

@Builder
public record HeatmapCellDTO(
        String rowLabel,    // ex. jour de la semaine ou pays
        String columnLabel, // ex. heure ou mois
        long value
) {}