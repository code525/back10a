package freight.atexproject.mapper;


import freight.atexproject.dtos.ValidationResponse;
import freight.atexproject.dtos.ValidationSummaryResponse;
import freight.atexproject.entity.AdminValidation;
import org.mapstruct.*;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface AdminValidationMapper {

    @Mapping(target = "requester.id",        source = "requester.id")
    @Mapping(target = "requester.firstName",  source = "requester.firstName")
    @Mapping(target = "requester.lastName",   source = "requester.lastName")
    @Mapping(target = "requester.email",      source = "requester.email")
    @Mapping(target = "validator.id",         source = "validator.id")
    @Mapping(target = "validator.firstName",  source = "validator.firstName")
    @Mapping(target = "validator.lastName",   source = "validator.lastName")
    @Mapping(target = "validator.email",      source = "validator.email")
    ValidationResponse toResponse(AdminValidation validation);

    @Mapping(target = "requesterEmail", source = "requester.email")
    @Mapping(target = "validatorEmail", source = "validator.email")
    ValidationSummaryResponse toSummaryResponse(AdminValidation validation);
}