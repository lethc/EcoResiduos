package com.edward00501.ecoresiduos.api;

/** Lo que responde el servidor al guardar un registro. Basta el código para saber que lo recibió. */
public class ResiduoResponse {
    private long id;
    private String codigo;

    public long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }
}
