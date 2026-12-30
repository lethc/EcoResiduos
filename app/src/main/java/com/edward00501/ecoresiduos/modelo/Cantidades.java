package com.edward00501.ecoresiduos.modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Lectura, cálculo y escritura de cantidades. */
public final class Cantidades {
    /** Tope por registro, para atrapar números escritos con ceros de más. */
    public static final double MAXIMO = 100_000;
    public static final int MAXIMO_RECIPIENTES = 999;

    private Cantidades() {
    }

    /** Acepta coma o punto decimal. Devuelve NaN si no es un número mayor que cero dentro del tope. */
    public static double leer(CharSequence texto) {
        String limpio = texto == null ? "" : texto.toString().trim().replace(',', '.');
        if (!limpio.matches("\\d{1,9}(\\.\\d*)?|\\.\\d+")) return Double.NaN;
        double valor = redondear(Double.parseDouble(limpio));
        return valor > 0 && valor <= MAXIMO ? valor : Double.NaN;
    }

    public static double total(double porRecipiente, int recipientes) {
        return redondear(BigDecimal.valueOf(porRecipiente).multiply(BigDecimal.valueOf(recipientes)).doubleValue());
    }

    private static double redondear(double valor) {
        return BigDecimal.valueOf(valor).setScale(3, RoundingMode.HALF_UP).doubleValue();
    }

    public static String numero(double valor) {
        return new DecimalFormat("#,##0.###", simbolos()).format(valor);
    }

    /** Para volver a poner una cantidad en un campo de texto: sin separador de miles. */
    public static String paraEditar(double valor) {
        return new DecimalFormat("0.###", simbolos()).format(valor);
    }

    public static String con(double valor, Unidad unidad) {
        return numero(valor) + " " + unidad.simbolo;
    }

    /** Un total en kilogramos o en litros. Los totales no necesitan más de dos decimales. */
    public static String deBase(double base, Unidad.Magnitud magnitud) {
        return new DecimalFormat("#,##0.##", simbolos()).format(base)
                + (magnitud == Unidad.Magnitud.PESO ? " kg" : " L");
    }

    // En el Perú el punto separa los decimales y la coma, los miles.
    private static DecimalFormatSymbols simbolos() {
        return DecimalFormatSymbols.getInstance(Locale.US);
    }
}
