package com.edward00501.ecoresiduos.reportes;

import android.content.Context;

import com.edward00501.ecoresiduos.R;
import com.edward00501.ecoresiduos.modelo.Cantidades;
import com.edward00501.ecoresiduos.modelo.Residuo;
import com.edward00501.ecoresiduos.modelo.Resumen;

/** El reporte como tabla para una hoja de cálculo. */
public final class ReporteCsv {
    private ReporteCsv() {
    }

    public static String escribir(Context contexto, Resumen resumen) {
        // La marca inicial hace que Excel reconozca las tildes.
        StringBuilder csv = new StringBuilder("\uFEFF");
        fila(csv, contexto.getString(R.string.columna_fecha), contexto.getString(R.string.columna_residuo),
                contexto.getString(R.string.columna_cantidad), contexto.getString(R.string.columna_unidad),
                contexto.getString(R.string.columna_lugar), contexto.getString(R.string.columna_trabajador),
                contexto.getString(R.string.columna_observaciones), contexto.getString(R.string.columna_codigo));
        for (Residuo r : resumen.registros) {
            fila(csv, r.fecha().toString(), contexto.getString(r.tipo().nombre), Cantidades.paraEditar(r.cantidad()),
                    r.unidad().simbolo, r.ubicacion(), r.trabajador(), r.observaciones(), r.codigo());
        }
        return csv.toString();
    }

    private static void fila(StringBuilder csv, String... celdas) {
        for (int i = 0; i < celdas.length; i++) {
            if (i > 0) csv.append(',');
            csv.append(celda(celdas[i]));
        }
        csv.append("\r\n");
    }

    static String celda(String texto) {
        // Un texto que empieza así se ejecutaría como fórmula al abrirlo.
        if (!texto.isEmpty() && "=+-@\t\r".indexOf(texto.charAt(0)) >= 0) texto = "'" + texto;
        return texto.matches("(?s).*[\",\\r\\n].*") ? '"' + texto.replace("\"", "\"\"") + '"' : texto;
    }
}
