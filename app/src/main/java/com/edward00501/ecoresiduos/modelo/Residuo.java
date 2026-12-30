package com.edward00501.ecoresiduos.modelo;

import java.time.LocalDate;

/**
 * Un registro de recolección.
 *
 * @param id         número en este celular; 0 si aún no se guardó
 * @param codigo     identificador único que comparten el celular y el servidor
 * @param trabajador quién hizo el registro
 * @param version    sube con cada cambio, para no dar por enviado algo que se editó mientras tanto
 * @param enviado    si el servidor ya tiene la última versión
 */
public record Residuo(
        long id,
        String codigo,
        TipoResiduo tipo,
        double cantidad,
        Unidad unidad,
        LocalDate fecha,
        String ubicacion,
        String observaciones,
        String trabajador,
        int version,
        boolean enviado) {

    /** La cantidad en kilogramos o en litros, según la unidad. */
    public double cantidadBase() {
        return cantidad * unidad.factor;
    }
}
