package com.edward00501.ecoresiduos.modelo;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.edward00501.ecoresiduos.R;

/**
 * Los siete tipos de residuo del ámbito no municipal, con el color de contenedor que les da
 * la norma técnica peruana NTP 900.058:2019.
 */
public enum TipoResiduo {
    PAPEL("papel", R.string.tipo_papel, R.string.ejemplo_papel, R.color.tacho_azul, R.string.color_azul),
    PLASTICO("plastico", R.string.tipo_plastico, R.string.ejemplo_plastico, R.color.tacho_blanco, R.string.color_blanco),
    METAL("metal", R.string.tipo_metal, R.string.ejemplo_metal, R.color.tacho_amarillo, R.string.color_amarillo),
    VIDRIO("vidrio", R.string.tipo_vidrio, R.string.ejemplo_vidrio, R.color.tacho_plomo, R.string.color_plomo),
    ORGANICO("organico", R.string.tipo_organico, R.string.ejemplo_organico, R.color.tacho_marron, R.string.color_marron),
    PELIGROSO("peligroso", R.string.tipo_peligroso, R.string.ejemplo_peligroso, R.color.tacho_rojo, R.string.color_rojo),
    NO_APROVECHABLE("no_aprovechable", R.string.tipo_no_aprovechable, R.string.ejemplo_no_aprovechable, R.color.tacho_negro, R.string.color_negro);

    /** Lo que se guarda en la base de datos y se envía a la API. */
    public final String clave;
    @StringRes public final int nombre;
    @StringRes public final int ejemplo;
    @ColorRes public final int color;
    @StringRes public final int nombreColor;

    TipoResiduo(String clave, int nombre, int ejemplo, int color, int nombreColor) {
        this.clave = clave;
        this.nombre = nombre;
        this.ejemplo = ejemplo;
        this.color = color;
        this.nombreColor = nombreColor;
    }

    @NonNull
    public static TipoResiduo deClave(String clave) {
        for (TipoResiduo tipo : values()) {
            if (tipo.clave.equals(clave)) return tipo;
        }
        throw new IllegalArgumentException("Tipo de residuo desconocido: " + clave);
    }
}
