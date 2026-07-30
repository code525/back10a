package freight.atexproject.mapper;

import freight.atexproject.dtos.*;
import freight.atexproject.entity.Quotation;
import org.mapstruct.*;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface QuotationMapper {

    @Mapping(target = "inquiry.id",              source = "inquiry.id")
    @Mapping(target = "inquiry.referenceNumber", source = "inquiry.referenceNumber")
    @Mapping(target = "inquiry.title",           source = "inquiry.title")
    @Mapping(target = "rfq.id",                  source = "rfq.id")
    @Mapping(target = "rfq.referenceNumber",     source = "rfq.referenceNumber")
    @Mapping(target = "rfq.title",               source = "rfq.title")
    @Mapping(target = "supplier.id",             source = "supplier.id")
    @Mapping(target = "supplier.firstName",      source = "supplier.firstName")
    @Mapping(target = "supplier.lastName",       source = "supplier.lastName")
    @Mapping(target = "supplier.email",          source = "supplier.email")
    @Mapping(target = "supplier.companyName",    source = "supplier.companyName")
    @Mapping(target = "reviewedBy.id",           source = "reviewedBy.id")
    @Mapping(target = "reviewedBy.firstName",    source = "reviewedBy.firstName")
    @Mapping(target = "reviewedBy.lastName",     source = "reviewedBy.lastName")
    @Mapping(target = "reviewedBy.email",        source = "reviewedBy.email")
    QuotationResponse toResponse(Quotation quotation);

    @Mapping(target = "parentType",
            expression = "java(quotation.getInquiry() != null ? \"INQUIRY\" : \"RFQ\")")
    @Mapping(target = "parentId",
            expression = "java(quotation.getInquiry() != null ? quotation.getInquiry().getId() : quotation.getRfq().getId())")
    @Mapping(target = "parentReferenceNumber", source = "parentReferenceNumber")
    @Mapping(target = "parentTitle",
            expression = "java(quotation.getInquiry() != null ? quotation.getInquiry().getTitle() : quotation.getRfq().getTitle())")
    @Mapping(target = "supplierCompanyName", source = "supplier.companyName")
    @Mapping(target = "supplierId", source = "supplier.id")

    QuotationSummaryResponse toSummaryResponse(Quotation quotation);
}