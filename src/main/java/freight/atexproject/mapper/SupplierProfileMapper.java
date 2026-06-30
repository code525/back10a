package freight.atexproject.mapper;

import freight.atexproject.dtos.SupplierProfileResponse;
import freight.atexproject.entity.SupplierProfile;
import org.mapstruct.*;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface SupplierProfileMapper {

    @Mapping(target = "supplierId",    source = "supplier.id")
    @Mapping(target = "supplierEmail", source = "supplier.email")
    SupplierProfileResponse toResponse(SupplierProfile profile);
}