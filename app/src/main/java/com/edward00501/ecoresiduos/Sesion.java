package com.edward00501.ecoresiduos;

import android.content.Context;
import android.content.SharedPreferences;

/** Quién usa la app y a qué servidor envía. */
public final class Sesion {
    private Sesion() {
    }

    private static SharedPreferences ajustes(Context contexto) {
        return contexto.getSharedPreferences("sesion", Context.MODE_PRIVATE);
    }

    public static String trabajador(Context contexto) {
        return ajustes(contexto).getString("trabajador", "");
    }

    public static void entrar(Context contexto, String trabajador) {
        ajustes(contexto).edit().putString("trabajador", trabajador).apply();
    }

    public static void salir(Context contexto) {
        ajustes(contexto).edit().remove("trabajador").apply();
    }

    /** Vacío si no se configuró: los registros se quedan en el celular. */
    public static String servidor(Context contexto) {
        return ajustes(contexto).getString("servidor", "");
    }

    public static void ponerServidor(Context contexto, String servidor) {
        ajustes(contexto).edit().putString("servidor", servidor).apply();
    }
}
