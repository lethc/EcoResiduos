package com.edward00501.ecoresiduos.api;

import com.edward00501.ecoresiduos.modelo.Residuo;

/** Lo que se envía al servidor por cada registro. */
public class ResiduoRequest {
    private final String codigo;
    private final String tipo;
    private final double cantidad;
    private final String unidad;
    private final String fecha;
    private final String ubicacion;
    private final String observaciones;
    private final String trabajador;

    public ResiduoRequest(Residuo r) {
        codigo = r.codigo();
        tipo = r.tipo().clave;
        cantidad = r.cantidad();
        unidad = r.unidad().simbolo;
        fecha = r.fecha().toString();
        ubicacion = r.ubicacion();
        observaciones = r.observaciones();
        trabajador = r.trabajador();
    }
}
