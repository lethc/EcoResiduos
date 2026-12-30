package com.edward00501.ecoresiduos.vistas;

import android.text.Editable;
import android.text.TextWatcher;

/** Avisa cada vez que cambia el texto de un campo. */
public class AlEscribir implements TextWatcher {
    private final Runnable accion;

    public AlEscribir(Runnable accion) {
        this.accion = accion;
    }

    @Override
    public void beforeTextChanged(CharSequence texto, int inicio, int antes, int despues) {
    }

    @Override
    public void onTextChanged(CharSequence texto, int inicio, int antes, int despues) {
    }

    @Override
    public void afterTextChanged(Editable texto) {
        accion.run();
    }
}
