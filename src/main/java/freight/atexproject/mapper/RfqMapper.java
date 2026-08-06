package freight.atexproject.mapper;

import freight.atexproject.dtos.RfqResponse;
import freight.atexproject.dtos.RfqSummaryResponse;
import freight.atexproject.entity.Rfq;
import org.mapstruct.*;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        uses = InquiryMapper.class
)
public interface RfqMapper {

    @Mapping(target = "buyer.id",              source = "buyer.id")
    @Mapping(target = "buyer.firstName",       source = "buyer.firstName")
    @Mapping(target = "buyer.lastName",        source = "buyer.lastName")
    @Mapping(target = "buyer.email",           source = "buyer.email")
    @Mapping(target = "buyer.companyName",     source = "buyer.companyName")
    @Mapping(target = "validatedBy.id",        source = "validatedBy.id")
    @Mapping(target = "validatedBy.firstName", source = "validatedBy.firstName")
    @Mapping(target = "validatedBy.lastName",  source = "validatedBy.lastName")
    @Mapping(target = "validatedBy.email",     source = "validatedBy.email")
    @Mapping(target = "form",                  source = "form")
    RfqResponse toResponse(Rfq rfq);

    @Mapping(target = "buyerCompanyName", source = "buyer.companyName")
    @Mapping(target = "form",             source = "form")
    RfqSummaryResponse toSummaryResponse(Rfq rfq);



//    @Mapping(target = "buyerCompanyName", source = "buyer.companyName")
//    RfqSummaryResponse toSummaryResponse(Rfq rfq);
}