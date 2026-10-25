package cl.duoc.oursour.catalog_service.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

final class Paginas {

    static final int TAMANO_MAXIMO = 50;

    private Paginas() {}

    // page desde 0 y size entre 1 y 50 (contrato 1.1)
    static Pageable de(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), TAMANO_MAXIMO), sort);
    }
}
