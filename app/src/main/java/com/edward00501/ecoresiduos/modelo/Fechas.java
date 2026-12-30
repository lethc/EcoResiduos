package com.edward00501.ecoresiduos.modelo;

import android.content.Context;

import com.edward00501.ecoresiduos.R;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class Fechas {
    private static final Locale PERU = new Locale("es", "PE");
    private static final DateTimeFormatter CORTA = DateTimeFormatter.ofPattern("d 'de' MMMM", PERU);
    private static final DateTimeFormatter LARGA = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", PERU);
    private static final DateTimeFormatter NUMEROS = DateTimeFormatter.ofPattern("dd/MM/yyyy", PERU);

    private Fechas() {
    }

    /** «Hoy», «Ayer» o la fecha; con el año solo si no es el actual. */
    public static String cercana(Context contexto, LocalDate fecha) {
        LocalDate hoy = LocalDate.now();
        if (fecha.equals(hoy)) return contexto.getString(R.string.hoy);
        if (fecha.equals(hoy.minusDays(1))) return contexto.getString(R.string.ayer);
        return fecha.format(fecha.getYear() == hoy.getYear() ? CORTA : LARGA);
    }

    /** Como la anterior, pero siempre con la fecha exacta. */
    public static String completa(Context contexto, LocalDate fecha) {
        String cercana = cercana(contexto, fecha);
        return fecha.isBefore(LocalDate.now().minusDays(1)) ? fecha.format(LARGA)
                : contexto.getString(R.string.fecha_completa, cercana, fecha.format(LARGA));
    }

    public static String numeros(LocalDate fecha) {
        return fecha.format(NUMEROS);
    }

    public static String rango(LocalDate desde, LocalDate hasta) {
        return desde.equals(hasta) ? numeros(desde) : numeros(desde) + " a " + numeros(hasta);
    }
}
