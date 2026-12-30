package com.edward00501.ecoresiduos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;

import com.edward00501.ecoresiduos.modelo.Filtro;
import com.edward00501.ecoresiduos.modelo.Resumen;
import com.edward00501.ecoresiduos.modelo.TipoResiduo;
import com.edward00501.ecoresiduos.modelo.Unidad;
import com.edward00501.ecoresiduos.reportes.ReporteCsv;
import com.edward00501.ecoresiduos.reportes.ReportePdf;

import org.junit.Test;

import java.time.LocalDate;

public class ReportesTest extends Base {
    private final LocalDate hoy = LocalDate.now();

    @Test
    public void elCsvProtegeComasComillasYFormulas() {
        base.agregar(TipoResiduo.PAPEL, 1234.5, Unidad.KG, LocalDate.of(2026, 9, 14), "=1+1", "Dijo \"sí\", y firmó", ROSA);
        String[] lineas = ReporteCsv.escribir(app, new Resumen(base.listar())).split("\r\n");

        assertEquals("\uFEFFFecha,Residuo,Cantidad,Unidad,Lugar,Registró,Observaciones,Código", lineas[0]);
        assertTrue(lineas[1], lineas[1].startsWith(
                "2026-09-14,Papel y cartón,1234.5,kg,'=1+1,Rosa Pérez,\"Dijo \"\"sí\"\", y firmó\","));
    }

    @Test
    public void elPdfRepiteLaCabeceraEnCadaPagina() {
        ejemplo();
        assertEquals(1, dibujar("pdf", Filtro.entre(hoy.minusDays(7), hoy)));
        for (int i = 0; i < 70; i++) {
            agregar(TipoResiduo.values()[i % 7], 1 + i, Unidad.KG, hoy, "Un lugar con un nombre bastante largo " + i % 3);
        }
        assertEquals(5, dibujar("pdf-largo", new Filtro(hoy.minusDays(7), hoy, null, null, Unidad.Magnitud.PESO, 2)));
    }

    private int dibujar(String nombre, Filtro filtro) {
        ReportePdf pdf = new ReportePdf(app, new Resumen(base.listar(filtro)), filtro);
        for (int n = 0; n < pdf.cuantasPaginas(); n++) {
            Bitmap hoja = Bitmap.createBitmap(595 * 2, 842 * 2, Bitmap.Config.ARGB_8888);
            hoja.eraseColor(Color.WHITE);
            Canvas lienzo = new Canvas(hoja);
            lienzo.scale(2, 2);
            pdf.dibujarPagina(lienzo, n);
            guardar(hoja, nombre + "-" + (n + 1));
        }
        return pdf.cuantasPaginas();
    }
}
