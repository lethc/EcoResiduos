package com.edward00501.ecoresiduos;

import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.VisibleForTesting;
import androidx.core.content.FileProvider;
import androidx.core.util.Pair;
import androidx.lifecycle.ViewModelProvider;

import com.edward00501.ecoresiduos.database.DatabaseHelper;
import com.edward00501.ecoresiduos.databinding.ActivityReportesBinding;
import com.edward00501.ecoresiduos.databinding.ItemReporteBinding;
import com.edward00501.ecoresiduos.modelo.Fechas;
import com.edward00501.ecoresiduos.modelo.Filtro;
import com.edward00501.ecoresiduos.modelo.Resumen;
import com.edward00501.ecoresiduos.modelo.Unidad;
import com.edward00501.ecoresiduos.reportes.ReporteCsv;
import com.edward00501.ecoresiduos.reportes.ReportePdf;
import com.edward00501.ecoresiduos.reportes.ReporteViewModel;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Totales por fecha, tipo, lugar y cantidad, que se pueden enviar como PDF o CSV. */
public class ReportesActivity extends PantallaActivity {
    private ActivityReportesBinding vista;
    private ReporteViewModel modelo;
    private Resumen resumen;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        vista = ActivityReportesBinding.inflate(getLayoutInflater());
        mostrar(vista.getRoot());
        conVolver(vista.barra);

        modelo = new ViewModelProvider(this).get(ReporteViewModel.class);
        modelo.filtro.observe(this, this::cargar);

        LocalDate hoy = LocalDate.now();
        vista.hoy.setOnClickListener(v -> fechas(hoy, hoy));
        vista.semana.setOnClickListener(v -> fechas(hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)), hoy));
        vista.mes.setOnClickListener(v -> fechas(hoy.withDayOfMonth(1), hoy));
        vista.otro.setOnClickListener(v -> elegirFechas());
        vista.filtrar.setOnClickListener(v -> new FiltrosFragment().show(getSupportFragmentManager(), "filtros"));
        vista.pdf.setOnClickListener(v -> enviar("pdf", "application/pdf",
                salida -> new ReportePdf(this, resumen, filtro()).escribir(salida)));
        vista.csv.setOnClickListener(v -> enviar("csv", "text/csv",
                salida -> salida.write(ReporteCsv.escribir(this, resumen).getBytes(StandardCharsets.UTF_8))));
    }

    private Filtro filtro() {
        return modelo.filtro.getValue();
    }

    private void fechas(LocalDate desde, LocalDate hasta) {
        modelo.filtro.setValue(filtro().conFechas(desde, hasta));
    }

    private void elegirFechas() {
        MaterialDatePicker<Pair<Long, Long>> calendario = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText(R.string.reportes_elegir_fechas)
                .setSelection(new Pair<>(milisegundos(filtro().desde()), milisegundos(filtro().hasta())))
                .setCalendarConstraints(new CalendarConstraints.Builder()
                        .setValidator(DateValidatorPointBackward.now()).build())
                .build();
        calendario.addOnPositiveButtonClickListener(rango -> fechas(dia(rango.first), dia(rango.second)));
        calendario.show(getSupportFragmentManager(), "fechas");
    }

    // El calendario trabaja en UTC.
    private static long milisegundos(LocalDate fecha) {
        return fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    private static LocalDate dia(long milisegundos) {
        return Instant.ofEpochMilli(milisegundos).atZone(ZoneOffset.UTC).toLocalDate();
    }

    private void cargar(Filtro filtro) {
        resumen = new Resumen(DatabaseHelper.de(this).listar(filtro));
        boolean vacio = resumen.registros.isEmpty();

        vista.rango.setText(Fechas.rango(filtro.desde(), filtro.hasta()));
        vista.filtrar.setText(filtro.extras() == 0 ? getString(R.string.reportes_filtrar)
                : getString(R.string.reportes_filtrar_con, filtro.extras()));
        vista.contenido.setVisibility(vacio ? View.GONE : View.VISIBLE);
        vista.vacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
        vista.vacioDibujo.setNivel(0);
        vista.pdf.setEnabled(!vacio);
        vista.csv.setEnabled(!vacio);
        if (vacio) return;

        vista.total.setText(resumen.total.texto());
        vista.cuantos.setText(cuantos(resumen.total));
        barras(vista.porTipo, resumen.porTipo, tipo -> getString(tipo.nombre), tipo -> getColor(tipo.color));
        barras(vista.porLugar, resumen.porUbicacion, lugar -> lugar, lugar -> getColor(R.color.verde));
    }

    /** Los kilogramos y los litros van aparte: una sola barra no puede comparar los dos. */
    private <K> void barras(LinearLayout grupo, Map<K, Resumen.Total> totales,
                            Function<K, String> nombre, Function<K, Integer> color) {
        grupo.removeAllViews();
        boolean ambas = resumen.total.peso > 0 && resumen.total.volumen > 0;
        for (Unidad.Magnitud magnitud : Unidad.Magnitud.values()) {
            List<Resumen.Barra<K>> barras = Resumen.barras(totales, magnitud);
            if (ambas) {
                TextView titulo = new TextView(this);
                titulo.setTextAppearance(R.style.Texto_Suave);
                titulo.setText(magnitud == Unidad.Magnitud.PESO ? R.string.reportes_en_peso : R.string.reportes_en_volumen);
                titulo.setPadding(0, getResources().getDimensionPixelSize(R.dimen.antes_grupo), 0, 0);
                grupo.addView(titulo);
            }
            for (Resumen.Barra<K> barra : barras) {
                ItemReporteBinding fila = ItemReporteBinding.inflate(LayoutInflater.from(this), grupo, true);
                fila.nombre.setText(nombre.apply(barra.clave()));
                fila.total.setText(barra.cantidad());
                fila.barra.setColor(color.apply(barra.clave()));
                fila.barra.setNivel(barra.nivel());
                fila.getRoot().setContentDescription(
                        getString(R.string.reportes_fila, fila.nombre.getText(), barra.cantidad()));
            }
        }
    }

    private String cuantos(Resumen.Total total) {
        return getResources().getQuantityString(R.plurals.registros, total.registros, total.registros);
    }

    private interface Escritor {
        void escribir(OutputStream salida) throws IOException;
    }

    /** Crea el archivo y deja elegir con qué app se envía: correo, mensajes, Drive… */
    private void enviar(String extension, String tipo, Escritor escritor) {
        Uri uri;
        try {
            uri = FileProvider.getUriForFile(this, getPackageName() + ".archivos", crear(extension, escritor));
        } catch (IOException e) {
            avisarSobre(vista.pdf, getString(R.string.reportes_error));
            return;
        }
        Intent envio = new Intent(Intent.ACTION_SEND)
                .setType(tipo)
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.pdf_titulo) + ", "
                        + Fechas.rango(filtro().desde(), filtro().hasta()))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        envio.setClipData(ClipData.newRawUri(null, uri));
        startActivity(Intent.createChooser(envio, getString(R.string.reportes_enviar)));
    }

    @VisibleForTesting
    static String nombreArchivo(Filtro filtro, String extension) {
        return "residuos_" + filtro.desde() + "_" + filtro.hasta() + "." + extension;
    }

    private File crear(String extension, Escritor escritor) throws IOException {
        File carpeta = new File(getCacheDir(), "reportes");
        if (!carpeta.isDirectory() && !carpeta.mkdirs()) throw new IOException("No se pudo crear " + carpeta);
        File archivo = new File(carpeta, nombreArchivo(filtro(), extension));
        try (OutputStream salida = new FileOutputStream(archivo)) {
            escritor.escribir(salida);
        }
        return archivo;
    }
}
