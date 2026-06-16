package freight.atexproject.mapper;

import freight.atexproject.dtos.CreateInquiryRequest;
import freight.atexproject.dtos.InquiryResponse;
import freight.atexproject.dtos.InquirySummaryResponse;
import freight.atexproject.entity.Inquiry;
import org.mapstruct.*;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface InquiryMapper {

    @Mapping(target = "id",          ignore = true)
    @Mapping(target = "rfq",         ignore = true)
    @Mapping(target = "supplier",    ignore = true)
    @Mapping(target = "status",      ignore = true)
    @Mapping(target = "answer",      ignore = true)
    @Mapping(target = "answeredBy",  ignore = true)
    @Mapping(target = "answeredAt",  ignore = true)
    @Mapping(target = "createdAt",   ignore = true)
    @Mapping(target = "updatedAt",   ignore = true)
    @Mapping(target = "isPublic",    source = "isPublic", defaultValue = "false")
    Inquiry toEntity(CreateInquiryRequest request);

    @Mapping(target = "rfq.id",            source = "rfq.id")
    @Mapping(target = "rfq.referenceNumber", source = "rfq.referenceNumber")
    @Mapping(target = "rfq.title",         source = "rfq.title")
    @Mapping(target = "supplier.id",          source = "supplier.id")
    @Mapping(target = "supplier.firstName",   source = "supplier.firstName")
    @Mapping(target = "supplier.lastName",    source = "supplier.lastName")
    @Mapping(target = "supplier.email",       source = "supplier.email")
    @Mapping(target = "supplier.companyName", source = "supplier.companyName")
    @Mapping(target = "answeredBy.id",        source = "answeredBy.id")
    @Mapping(target = "answeredBy.firstName", source = "answeredBy.firstName")
    @Mapping(target = "answeredBy.lastName",  source = "answeredBy.lastName")
    @Mapping(target = "answeredBy.email",     source = "answeredBy.email")
    InquiryResponse toResponse(Inquiry inquiry);

    @Mapping(target = "rfqReferenceNumber",  source = "rfq.referenceNumber")
    @Mapping(target = "rfqTitle",            source = "rfq.title")
    @Mapping(target = "supplierCompanyName", source = "supplier.companyName")
    InquirySummaryResponse toSummaryResponse(Inquiry inquiry);
}