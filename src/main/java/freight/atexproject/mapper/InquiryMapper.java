package freight.atexproject.mapper;

import freight.atexproject.dtos.*;
import freight.atexproject.entity.Inquiry;
import freight.atexproject.entity.QuotationRequestForm;
import org.mapstruct.*;


@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface InquiryMapper {

    // Embeddable form mapping
    QuotationRequestForm toFormEntity(QuotationRequestFormDto dto);

    QuotationRequestFormResponse toFormResponse(QuotationRequestForm form);

    // Inquiry full response
    @Mapping(target = "buyer.id",                  source = "buyer.id")
    @Mapping(target = "buyer.firstName",           source = "buyer.firstName")
    @Mapping(target = "buyer.lastName",            source = "buyer.lastName")
    @Mapping(target = "buyer.email",               source = "buyer.email")
    @Mapping(target = "buyer.companyName",         source = "buyer.companyName")
    @Mapping(target = "product.id",                source = "product.id")
    @Mapping(target = "product.name",              source = "product.name")
    @Mapping(target = "product.category",          source = "product.category")
    @Mapping(target = "product.unitOfMeasure",     source = "product.unitOfMeasure")
    @Mapping(target = "product.supplierCompanyName", source = "product.supplier.companyName")
    @Mapping(target = "validatedBy.id",            source = "validatedBy.id")
    @Mapping(target = "validatedBy.firstName",     source = "validatedBy.firstName")
    @Mapping(target = "validatedBy.lastName",      source = "validatedBy.lastName")
    @Mapping(target = "validatedBy.email",         source = "validatedBy.email")
    @Mapping(target = "form",                      source = "form")
    InquiryResponse toResponse(Inquiry inquiry);

    @Mapping(target = "buyerCompanyName", source = "buyer.companyName")
    @Mapping(target = "productName",      source = "product.name")
    @Mapping(target = "productCategory",  source = "product.category")
    InquirySummaryResponse toSummaryResponse(Inquiry inquiry);
}