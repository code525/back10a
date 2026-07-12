package freight.atexproject.mapper;

import freight.atexproject.dtos.CreateProductRequest;
import freight.atexproject.dtos.UpdateProductRequest;
import freight.atexproject.dtos.ProductResponse;
import freight.atexproject.dtos.ProductSummaryResponse;
import freight.atexproject.entity.Product;
import org.mapstruct.*;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface ProductMapper {

    @Mapping(target = "id",              ignore = true)
    @Mapping(target = "status",          ignore = true)
    @Mapping(target = "supplier",        ignore = true)
    @Mapping(target = "validatedBy",     ignore = true)
    @Mapping(target = "validatedAt",     ignore = true)
    @Mapping(target = "rejectionReason", ignore = true)
    @Mapping(target = "createdAt",       ignore = true)
    @Mapping(target = "updatedAt",       ignore = true)
    @Mapping(target = "imageUrl",          ignore = true)
    Product toEntity(CreateProductRequest request);

    @Mapping(target = "supplier.id",          source = "supplier.id")
    @Mapping(target = "supplier.firstName",   source = "supplier.firstName")
    @Mapping(target = "supplier.lastName",    source = "supplier.lastName")
    @Mapping(target = "supplier.email",       source = "supplier.email")
    @Mapping(target = "supplier.companyName", source = "supplier.companyName")
    @Mapping(target = "validatedBy.id",       source = "validatedBy.id")
    @Mapping(target = "validatedBy.firstName",source = "validatedBy.firstName")
    @Mapping(target = "validatedBy.lastName", source = "validatedBy.lastName")
    @Mapping(target = "validatedBy.email",    source = "validatedBy.email")
    ProductResponse toResponse(Product product);

    @Mapping(target = "supplierCompanyName", source = "supplier.companyName")
    ProductSummaryResponse toSummaryResponse(Product product);

    @Mapping(target = "id",              ignore = true)
    @Mapping(target = "status",          ignore = true)
    @Mapping(target = "supplier",        ignore = true)
    @Mapping(target = "validatedBy",     ignore = true)
    @Mapping(target = "validatedAt",     ignore = true)
    @Mapping(target = "rejectionReason", ignore = true)
    @Mapping(target = "createdAt",       ignore = true)
    @Mapping(target = "updatedAt",       ignore = true)
    @Mapping(target = "imageUrl",        ignore = true)
    void updateEntityFromRequest(@MappingTarget Product product, UpdateProductRequest request);
}