package freight.atexproject.mapper;

import freight.atexproject.dtos.CreateRfqRequest;
import freight.atexproject.dtos.RfqItemRequest;
import freight.atexproject.dtos.UpdateRfqRequest;
import freight.atexproject.dtos.RfqItemResponse;
import freight.atexproject.dtos.RfqResponse;
import freight.atexproject.dtos.RfqSummaryResponse;
import freight.atexproject.entity.Rfq;
import freight.atexproject.entity.RfqItem;
import org.mapstruct.*;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface RfqMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "referenceNumber", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "buyer", ignore = true)
    @Mapping(target = "publishedAt", ignore = true)
    @Mapping(target = "closedAt", ignore = true)
    @Mapping(target = "items", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "currency", defaultValue = "USD")
    Rfq toEntity(CreateRfqRequest request);

    @Mapping(target = "buyer", source = "buyer")
    @Mapping(target = "buyer.id", source = "buyer.id")
    @Mapping(target = "buyer.firstName", source = "buyer.firstName")
    @Mapping(target = "buyer.lastName", source = "buyer.lastName")
    @Mapping(target = "buyer.email", source = "buyer.email")
    @Mapping(target = "buyer.companyName", source = "buyer.companyName")
    RfqResponse toResponse(Rfq rfq);

    @Mapping(target = "buyerCompanyName", source = "buyer.companyName")
    @Mapping(target = "itemCount", expression = "java(rfq.getItems() != null ? rfq.getItems().size() : 0)")
    RfqSummaryResponse toSummaryResponse(Rfq rfq);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "rfq", ignore = true)
    @Mapping(target = "itemNumber", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    RfqItem toItemEntity(RfqItemRequest request);

    RfqItemResponse toItemResponse(RfqItem item);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "referenceNumber", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "buyer", ignore = true)
    @Mapping(target = "publishedAt", ignore = true)
    @Mapping(target = "closedAt", ignore = true)
    @Mapping(target = "items", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromRequest(@MappingTarget Rfq rfq, UpdateRfqRequest request);
}