package com.edward00501.ecoresiduos.modelo;

import androidx.annotation.NonNull;

/** Unidades de medida. El factor las lleva a kilogramos o a litros, para poder sumarlas. */
public enum Unidad {
    KG("kg", Magnitud.PESO, 1),
    G("g", Magnitud.PESO, 0.001),
    T("t", Magnitud.PESO, 1000),
    L("L", Magnitud.VOLUMEN, 1),
    M3("m³", Magnitud.VOLUMEN, 1000);

    public enum Magnitud { PESO, VOLUMEN }

    /** Es el símbolo, y también lo que se guarda y se envía. */
    public final String simbolo;
    public final Magnitud magnitud;
    public final double factor;

    Unidad(String simbolo, Magnitud magnitud, double factor) {
        this.simbolo = simbolo;
        this.magnitud = magnitud;
        this.factor = factor;
    }

    @NonNull
    public static Unidad deSimbolo(String simbolo) {
        for (Unidad unidad : values()) {
            if (unidad.simbolo.equals(simbolo)) return unidad;
        }
        throw new IllegalArgumentException("Unidad desconocida: " + simbolo);
    }

    @NonNull
    @Override
    public String toString() {
        return simbolo;
    }
}
