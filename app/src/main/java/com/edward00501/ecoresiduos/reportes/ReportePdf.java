package com.edward00501.ecoresiduos.reportes;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;

import androidx.annotation.VisibleForTesting;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.edward00501.ecoresiduos.R;
import com.edward00501.ecoresiduos.Sesion;
import com.edward00501.ecoresiduos.modelo.Cantidades;
import com.edward00501.ecoresiduos.modelo.Fechas;
import com.edward00501.ecoresiduos.modelo.Filtro;
import com.edward00501.ecoresiduos.modelo.Residuo;
import com.edward00501.ecoresiduos.modelo.Resumen;
import com.edward00501.ecoresiduos.modelo.Unidad;

import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** El reporte en hojas A4: los totales por tipo y por lugar, y después cada registro. */
public final class ReportePdf {
    static final int ANCHO = 595;
    static final int ALTO = 842;
    private static final float MARGEN = 40;
    private static final float FIN = ALTO - 56;
    private static final float ALTO_FILA = 20;
    private static final float ALTO_LINEA = 13;
    // Dónde empieza cada columna del detalle.
    private static final float FECHA = MARGEN;
    private static final float RESIDUO = 108;
    private static final float CANTIDAD_FIN = 288;
    private static final float LUGAR = 304;
    private static final float TRABAJADOR = 432;
    private static final float DERECHA = ANCHO - MARGEN;

    private final Context contexto;
    private final Resumen resumen;
    private final Filtro filtro;
    private final TextPaint letra = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dibujo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface normal;
    private final Typeface negrita;
    private final int tinta;
    private final int suave;
    private final int linea;

    private enum Clase { TEXTO, TITULO, REGISTRO }

    /** Cada parte del reporte, con el alto que ocupa. Una página es una lista de partes. */
    private record Parte(float alto, Clase clase, Dibujante dibujante) {
    }

    private interface Dibujante {
        void dibujar(Canvas lienzo, float y);
    }

    private final List<List<Parte>> paginas = new ArrayList<>();

    public ReportePdf(Context contexto, Resumen resumen, Filtro filtro) {
        this.contexto = contexto;
        this.resumen = resumen;
        this.filtro = filtro;
        normal = ResourcesCompat.getFont(contexto, R.font.lexend_regular);
        negrita = ResourcesCompat.getFont(contexto, R.font.lexend_semibold);
        tinta = ContextCompat.getColor(contexto, R.color.tinta);
        suave = ContextCompat.getColor(contexto, R.color.tinta_suave);
        linea = ContextCompat.getColor(contexto, R.color.linea);
        repartir(partes());
    }

    public void escribir(OutputStream salida) throws IOException {
        PdfDocument documento = new PdfDocument();
        try {
            for (int n = 0; n < paginas.size(); n++) {
                PdfDocument.Page pagina = documento.startPage(
                        new PdfDocument.PageInfo.Builder(ANCHO, ALTO, n + 1).create());
                dibujarPagina(pagina.getCanvas(), n);
                documento.finishPage(pagina);
            }
            documento.writeTo(salida);
        } finally {
            documento.close();
        }
    }

    @VisibleForTesting
    public int cuantasPaginas() {
        return paginas.size();
    }

    @VisibleForTesting
    public void dibujarPagina(Canvas lienzo, int n) {
        float y = MARGEN;
        for (Parte parte : paginas.get(n)) {
            parte.dibujante.dibujar(lienzo, y);
            y += parte.alto;
        }
        String pie = contexto.getString(R.string.pdf_pagina, n + 1, paginas.size());
        texto(lienzo, pie, DERECHA - medir(pie, 9, false), ALTO - 30, 9, false, suave);
    }

    // Las partes del reporte

    private List<Parte> partes() {
        List<Parte> partes = new ArrayList<>();
        partes.add(new Parte(64, Clase.TEXTO, (c, y) -> {
            texto(c, contexto.getString(R.string.pdf_titulo), MARGEN, y + 20, 21, true, tinta);
            texto(c, contexto.getString(R.string.pdf_empresa), MARGEN, y + 40, 12, false, suave);
        }));
        partes.add(renglon(contexto.getString(R.string.pdf_periodo, Fechas.rango(filtro.desde(), filtro.hasta()))));
        String filtros = filtros();
        if (!filtros.isEmpty()) partes.add(renglon(contexto.getString(R.string.pdf_filtros, filtros)));
        partes.add(renglon(contexto.getString(R.string.pdf_emitido,
                Fechas.numeros(LocalDate.now()), Sesion.trabajador(contexto))));

        String cuantos = contexto.getResources().getQuantityString(
                R.plurals.registros, resumen.total.registros, resumen.total.registros);
        partes.add(new Parte(46, Clase.TEXTO, (c, y) -> texto(c,
                contexto.getString(R.string.pdf_total, resumen.total.texto(), cuantos), MARGEN, y + 32, 15, true, tinta)));

        partes.add(titulo(contexto.getString(R.string.reportes_tipo)));
        barras(partes, resumen.porTipo, tipo -> contexto.getString(tipo.nombre),
                tipo -> ContextCompat.getColor(contexto, tipo.color));
        partes.add(titulo(contexto.getString(R.string.reportes_lugar)));
        barras(partes, resumen.porUbicacion, lugar -> lugar,
                lugar -> ContextCompat.getColor(contexto, R.color.verde));

        partes.add(titulo(contexto.getString(R.string.pdf_detalle)));
        partes.add(cabecera());
        for (Residuo r : resumen.registros) partes.add(registro(r));
        return partes;
    }

    private <K> void barras(List<Parte> partes, Map<K, Resumen.Total> totales,
                            Function<K, String> nombre, Function<K, Integer> color) {
        boolean ambas = resumen.total.peso > 0 && resumen.total.volumen > 0;
        for (Unidad.Magnitud magnitud : Unidad.Magnitud.values()) {
            if (ambas) {
                String medida = contexto.getString(magnitud == Unidad.Magnitud.PESO
                        ? R.string.reportes_en_peso : R.string.reportes_en_volumen);
                partes.add(new Parte(20, Clase.TITULO, (c, y) -> texto(c, medida, MARGEN, y + 14, 10.5f, false, suave)));
            }
            for (Resumen.Barra<K> barra : Resumen.barras(totales, magnitud)) {
                partes.add(barra(nombre.apply(barra.clave()), barra.cantidad(), barra.nivel(), color.apply(barra.clave())));
            }
        }
    }

    private void repartir(List<Parte> partes) {
        List<Parte> pagina = new ArrayList<>();
        paginas.add(pagina);
        float y = MARGEN;
        for (int i = 0; i < partes.size(); i++) {
            Parte parte = partes.get(i);
            // Un título no se queda solo al final de la página.
            float necesario = parte.alto;
            for (int j = i; partes.get(j).clase == Clase.TITULO && j + 1 < partes.size(); j++) necesario += partes.get(j + 1).alto;
            if (y + necesario > FIN) {
                pagina = new ArrayList<>();
                paginas.add(pagina);
                y = MARGEN;
                if (parte.clase == Clase.REGISTRO) {
                    Parte cabecera = cabecera();
                    pagina.add(cabecera);
                    y += cabecera.alto;
                }
            }
            pagina.add(parte);
            y += parte.alto;
        }
    }

    private Parte renglon(String contenido) {
        return new Parte(16, Clase.TEXTO, (c, y) -> texto(c, contenido, MARGEN, y + 11, 10.5f, false, suave));
    }

    private Parte titulo(String contenido) {
        return new Parte(38, Clase.TITULO, (c, y) -> texto(c, contenido, MARGEN, y + 28, 12.5f, true, tinta));
    }

    private Parte barra(String nombre, String cantidad, float nivel, int color) {
        List<String> nombres = partir(nombre, 150, 10.5f);
        return new Parte(alto(nombres), Clase.TEXTO, (c, y) -> {
            lineas(c, nombres, MARGEN, y + 14, 10.5f);
            float inicio = 200;
            float ancho = 200 * Math.max(0.02f, nivel);
            dibujo.setStyle(Paint.Style.FILL);
            dibujo.setColor(color);
            c.drawRect(inicio, y + 5, inicio + ancho, y + 16, dibujo);
            // Sin borde, la barra del plástico, que es blanca, no se vería.
            dibujo.setStyle(Paint.Style.STROKE);
            dibujo.setStrokeWidth(0.75f);
            dibujo.setColor(suave);
            c.drawRect(inicio, y + 5, inicio + ancho, y + 16, dibujo);
            texto(c, cantidad, 412, y + 14, 10.5f, true, tinta);
        });
    }

    private Parte cabecera() {
        return new Parte(21, Clase.TITULO, (c, y) -> {
            texto(c, contexto.getString(R.string.columna_fecha), FECHA, y + 12, 9.5f, true, suave);
            texto(c, contexto.getString(R.string.columna_residuo), RESIDUO, y + 12, 9.5f, true, suave);
            String cantidad = contexto.getString(R.string.columna_cantidad);
            texto(c, cantidad, CANTIDAD_FIN - medir(cantidad, 9.5f, true), y + 12, 9.5f, true, suave);
            texto(c, contexto.getString(R.string.columna_lugar), LUGAR, y + 12, 9.5f, true, suave);
            texto(c, contexto.getString(R.string.columna_trabajador), TRABAJADOR, y + 12, 9.5f, true, suave);
            raya(c, y + 20);
        });
    }

    private Parte registro(Residuo r) {
        List<String> lugar = partir(r.ubicacion(), TRABAJADOR - LUGAR - 10, 9.5f);
        List<String> trabajador = partir(r.trabajador(), DERECHA - TRABAJADOR, 9.5f);
        float alto = Math.max(alto(lugar), alto(trabajador));
        return new Parte(alto, Clase.REGISTRO, (c, y) -> {
            float base = y + 13.5f;
            texto(c, Fechas.numeros(r.fecha()), FECHA, base, 9.5f, false, tinta);
            texto(c, contexto.getString(r.tipo().nombre), RESIDUO, base, 9.5f, false, tinta);
            String cantidad = Cantidades.con(r.cantidad(), r.unidad());
            texto(c, cantidad, CANTIDAD_FIN - medir(cantidad, 9.5f, false), base, 9.5f, false, tinta);
            lineas(c, lugar, LUGAR, base, 9.5f);
            lineas(c, trabajador, TRABAJADOR, base, 9.5f);
            raya(c, y + alto);
        });
    }

    private String filtros() {
        List<String> partes = new ArrayList<>();
        if (filtro.tipo() != null) partes.add(contexto.getString(filtro.tipo().nombre));
        if (filtro.ubicacion() != null) partes.add(filtro.ubicacion());
        if (filtro.magnitud() != null) {
            partes.add(filtro.minimo() > 0
                    ? contexto.getString(R.string.pdf_desde, Cantidades.deBase(filtro.minimo(), filtro.magnitud()))
                    : contexto.getString(filtro.magnitud() == Unidad.Magnitud.PESO
                            ? R.string.filtros_peso : R.string.filtros_volumen));
        }
        return TextUtils.join(", ", partes);
    }

    // Dibujo

    private void texto(Canvas c, String contenido, float x, float y, float tamano, boolean fuerte, int color) {
        preparar(tamano, fuerte);
        letra.setColor(color);
        c.drawText(contenido, x, y, letra);
    }

    private float medir(String contenido, float tamano, boolean fuerte) {
        preparar(tamano, fuerte);
        return letra.measureText(contenido);
    }

    /** Reparte en líneas un texto que no entra en su columna. */
    private List<String> partir(String contenido, float ancho, float tamano) {
        preparar(tamano, false);
        StaticLayout partes = StaticLayout.Builder
                .obtain(contenido, 0, contenido.length(), letra, (int) ancho).build();
        List<String> lineas = new ArrayList<>();
        for (int i = 0; i < partes.getLineCount(); i++) {
            lineas.add(contenido.substring(partes.getLineStart(i), partes.getLineEnd(i)).trim());
        }
        return lineas;
    }

    private static float alto(List<String> lineas) {
        return ALTO_FILA + (lineas.size() - 1) * ALTO_LINEA;
    }

    private void lineas(Canvas c, List<String> lineas, float x, float y, float tamano) {
        for (int i = 0; i < lineas.size(); i++) texto(c, lineas.get(i), x, y + i * ALTO_LINEA, tamano, false, tinta);
    }

    private void preparar(float tamano, boolean fuerte) {
        letra.setTypeface(fuerte ? negrita : normal);
        letra.setTextSize(tamano);
    }

    private void raya(Canvas c, float y) {
        dibujo.setStyle(Paint.Style.STROKE);
        dibujo.setStrokeWidth(0.75f);
        dibujo.setColor(linea);
        c.drawLine(MARGEN, y, DERECHA, y, dibujo);
    }
}
