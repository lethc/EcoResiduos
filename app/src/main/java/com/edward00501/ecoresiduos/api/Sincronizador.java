package com.edward00501.ecoresiduos.api;

import android.content.Context;

import com.edward00501.ecoresiduos.Sesion;
import com.edward00501.ecoresiduos.database.DatabaseHelper;
import com.edward00501.ecoresiduos.modelo.Residuo;

import java.io.IOException;

import com.google.gson.JsonParseException;

import retrofit2.Response;

/** Envía al servidor lo que falta. Usa la red: no se debe llamar desde el hilo de la pantalla. */
public final class Sincronizador {
    public enum Estado { COMPLETO, SIN_SERVIDOR, SIN_CONEXION, FALLO_SERVIDOR, RECHAZADO }

    public record Resultado(Estado estado, int enviados) {
    }

    private Sincronizador() {
    }

    public static synchronized Resultado sincronizar(Context contexto) {
        String servidor = Sesion.servidor(contexto);
        if (servidor.isEmpty()) return new Resultado(Estado.SIN_SERVIDOR, 0);

        DatabaseHelper base = DatabaseHelper.de(contexto);
        ApiService api = RetrofitClient.para(servidor);
        int enviados = 0;
        boolean rechazados = false;
        try {
            for (Residuo r : base.porEnviar()) {
                Response<ResiduoResponse> respuesta = api.guardar(new ResiduoRequest(r)).execute();
                if (respuesta.code() >= 500) return new Resultado(Estado.FALLO_SERVIDOR, enviados);
                // Otra página web también responde bien: solo vale si confirma este código.
                if (respuesta.isSuccessful() && respuesta.body() != null
                        && r.codigo().equals(respuesta.body().getCodigo())) {
                    base.marcarEnviado(r);
                    enviados++;
                } else {
                    rechazados = true;
                }
            }
            for (Residuo r : base.porBorrarEnServidor()) {
                Response<Void> respuesta = api.eliminar(r.codigo()).execute();
                if (respuesta.code() >= 500) return new Resultado(Estado.FALLO_SERVIDOR, enviados);
                // 404: nunca llegó al servidor o ya estaba borrado.
                if (respuesta.isSuccessful() || respuesta.code() == 404) {
                    base.olvidar(r);
                    enviados++;
                } else {
                    rechazados = true;
                }
            }
        } catch (JsonParseException e) {
            return new Resultado(Estado.RECHAZADO, enviados);
        } catch (IOException e) {
            return new Resultado(Estado.SIN_CONEXION, enviados);
        }
        return new Resultado(rechazados ? Estado.RECHAZADO : Estado.COMPLETO, enviados);
    }
}
