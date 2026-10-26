package cl.duoc.oursour.catalog_service.service;

import cl.duoc.oursour.catalog_service.dto.IngredienteResponse;
import cl.duoc.oursour.catalog_service.dto.ProductoResponse;
import cl.duoc.oursour.catalog_service.dto.ProductoSnapshotResponse;
import cl.duoc.oursour.catalog_service.dto.RecetaIngredienteResponse;
import cl.duoc.oursour.catalog_service.dto.RecetaResumenResponse;
import cl.duoc.oursour.catalog_service.entity.Ingrediente;
import cl.duoc.oursour.catalog_service.entity.Producto;
import cl.duoc.oursour.catalog_service.entity.Receta;
import cl.duoc.oursour.catalog_service.entity.RecetaIngrediente;

public final class CatalogMapper {

    private CatalogMapper() {}

    public static IngredienteResponse toResponse(Ingrediente i) {
        return new IngredienteResponse(i.getId(), i.getNombre(), i.getCategoria(), i.getActivo(), i.getGenerico());
    }

    public static ProductoResponse toResponse(Producto p) {
        if (p == null) return null;
        Integer ingredienteId = p.getIngrediente() == null ? null : p.getIngrediente().getId();
        return new ProductoResponse(p.getId(), p.getSku(), p.getNombre(), p.getDescripcion(),
                p.getPrecioUnitario(), p.getStockSimulado(), ingredienteId, p.getActivo());
    }

    public static ProductoSnapshotResponse toSnapshot(Producto p) {
        return new ProductoSnapshotResponse(p.getId(), p.getSku(), p.getNombre(),
                p.getPrecioUnitario(), p.getStockSimulado(), p.getActivo());
    }

    public static RecetaResumenResponse toResumen(Receta r) {
        return new RecetaResumenResponse(r.getId(), r.getTitulo(), r.getDescripcion(),
                r.getConAlcohol(), r.getImagenUrl());
    }

    public static RecetaIngredienteResponse toResponse(RecetaIngrediente ri, Producto cubre) {
        Ingrediente i = ri.getIngrediente();
        return new RecetaIngredienteResponse(i.getId(), i.getNombre(), i.getCategoria(),
                ri.getCantidad(), ri.getUnidad(), ri.getOpcional(), toResponse(cubre));
    }
}
