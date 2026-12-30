package com.edward00501.ecoresiduos.modelo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.LocalDate;

/**
 * Lo que debe cumplir un registro para entrar en un reporte. Lo que vale null no filtra.
 *
 * @param minimo cantidad mínima en kilogramos o litros; solo se usa si hay magnitud
 */
public record Filtro(
        @NonNull LocalDate desde,
        @NonNull LocalDate hasta,
        @Nullable TipoResiduo tipo,
        @Nullable String ubicacion,
        @Nullable Unidad.Magnitud magnitud,
        double minimo) {

    public static Filtro entre(LocalDate desde, LocalDate hasta) {
        return new Filtro(desde, hasta, null, null, null, 0);
    }

    public Filtro conFechas(LocalDate desde, LocalDate hasta) {
        return new Filtro(desde, hasta, tipo, ubicacion, magnitud, minimo);
    }

    public boolean acepta(Residuo r) {
        return !r.fecha().isBefore(desde)
                && !r.fecha().isAfter(hasta)
                && (tipo == null || r.tipo() == tipo)
                && (ubicacion == null || r.ubicacion().equalsIgnoreCase(ubicacion))
                && (magnitud == null || (r.unidad().magnitud == magnitud && r.cantidadBase() >= minimo));
    }

    /** Cuántos filtros hay además de las fechas. */
    public int extras() {
        return (tipo == null ? 0 : 1) + (ubicacion == null ? 0 : 1) + (magnitud == null ? 0 : 1);
    }
}
