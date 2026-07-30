package freight.atexproject.dtos;

import freight.atexproject.enums.MessageParentType;
import lombok.Builder;

import java.util.UUID;

@Builder
public record SendMessageRequest(
        MessageParentType parentType,
        UUID parentId,
        UUID supplierId, // requis si envoyé par un BUYER (choix du fil) ; ignoré si envoyé par un SUPPLIER (déduit de lui-même)
        String content
) {}