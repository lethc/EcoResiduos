package com.edward00501.ecoresiduos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.edward00501.ecoresiduos.modelo.Residuo;
import com.edward00501.ecoresiduos.modelo.TipoResiduo;
import com.edward00501.ecoresiduos.modelo.Unidad;
import com.edward00501.ecoresiduos.vistas.TachosView;

import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/** Recorre la app como una persona, con su base de datos real. */
public class PantallasTest extends Base {

    private <A extends Activity> A abrir(Class<A> pantalla, Intent intent) {
        A activa = Robolectric.buildActivity(pantalla, intent).setup().get();
        esperar();
        return activa;
    }

    private <A extends Activity> A abrir(Class<A> pantalla) {
        return abrir(pantalla, null);
    }

    private static void escribir(Activity a, int id, String texto) {
        ((EditText) a.findViewById(id)).setText(texto);
        esperar();
    }

    private static String texto(Activity a, int id) {
        return ((TextView) a.findViewById(id)).getText().toString();
    }

    private static boolean seVe(Activity a, int id) {
        return a.findViewById(id).isShown();
    }

    private static View tacho(Activity a, TipoResiduo tipo) {
        return a.<TachosView>findViewById(R.id.tachos).findViewWithTag(tipo);
    }

    private static View hoja(FragmentActivity a, String nombre) {
        a.getSupportFragmentManager().executePendingTransactions();
        esperar();
        return ((DialogFragment) a.getSupportFragmentManager().findFragmentByTag(nombre)).requireDialog()
                .getWindow().getDecorView();
    }

    private static void responderPregunta(int boton) {
        ((androidx.appcompat.app.AlertDialog) ShadowDialog.getLatestDialog()).getButton(boton).performClick();
        esperar();
    }

    @Test
    public void pideNombreYApellidoLaPrimeraVez() {
        Sesion.salir(app);
        MainActivity a = abrir(MainActivity.class);
        capturar(a, "1-ingreso");
        escribir(a, R.id.nombre, "Luis");
        tocar(a.findViewById(R.id.empezar));
        assertNull(shadowOf(a).getNextStartedActivity());

        escribir(a, R.id.nombre, "  Luis   Ramos ");
        tocar(a.findViewById(R.id.empezar));

        assertEquals("Luis Ramos", Sesion.trabajador(app));
        assertEquals(DashboardActivity.class.getName(), shadowOf(a).getNextStartedActivity().getComponent().getClassName());
        assertTrue(abrir(MainActivity.class).isFinishing());
    }

    @Test
    public void elPanelSumaLaSemanaYAbreElFormularioConElTipo() {
        agregar(TipoResiduo.PAPEL, 500, Unidad.KG, LocalDate.now().minusDays(8), "Antes");
        DashboardActivity vacio = abrir(DashboardActivity.class);
        assertEquals("0 kg", texto(vacio, R.id.total));
        capturar(vacio, "2-panel-vacio");
        agregar(TipoResiduo.PAPEL, 24, Unidad.KG, LocalDate.now(), "Oficinas");
        agregar(TipoResiduo.PELIGROSO, 20, Unidad.L, LocalDate.now(), "Taller");

        DashboardActivity a = abrir(DashboardActivity.class);
        assertEquals("24 kg y 20 L", texto(a, R.id.total));
        assertEquals("2 registros", texto(a, R.id.cuantos));
        assertEquals("Hola, Rosa", texto(a, R.id.saludo));
        assertEquals("Papel y cartón, contenedor azul, 24 kg",
                tacho(a, TipoResiduo.PAPEL).getContentDescription().toString());

        tocar(tacho(a, TipoResiduo.PELIGROSO));
        RegistrarResiduoActivity formulario = abrir(RegistrarResiduoActivity.class, shadowOf(a).getNextStartedActivity());
        assertTrue(tacho(formulario, TipoResiduo.PELIGROSO).isSelected());
        assertTrue(seVe(formulario, R.id.seguridad));
    }

    @Test
    public void registraCalculandoElTotalDeVariasBolsas() {
        RegistrarResiduoActivity a = abrir(RegistrarResiduoActivity.class);
        capturar(a, "3-registrar-vacio");
        tocar(tacho(a, TipoResiduo.PLASTICO));
        assertFalse(seVe(a, R.id.seguridad));
        escribir(a, R.id.cantidad, "2,5");
        tocar(a.findViewById(R.id.mas));
        tocar(a.findViewById(R.id.mas));
        assertEquals("Total: 7.5 kg", texto(a, R.id.total));
        escribir(a, R.id.ubicacion, " Almacén 2 ");
        capturar(a, "4-registrar");
        tocar(a.findViewById(R.id.guardar));

        assertTrue(a.isFinishing());
        Residuo r = base.listar().get(0);
        assertEquals(TipoResiduo.PLASTICO, r.tipo());
        assertEquals(7.5, r.cantidad(), 0);
        assertEquals("Almacén 2", r.ubicacion());
        assertEquals(LocalDate.now(), r.fecha());
        assertEquals(ROSA, r.trabajador());

        // El siguiente registro propone el mismo lugar y se puede cerrar sin preguntas.
        RegistrarResiduoActivity otro = abrir(RegistrarResiduoActivity.class);
        assertEquals("Almacén 2", texto(otro, R.id.ubicacion));
        otro.getOnBackPressedDispatcher().onBackPressed();
        assertTrue(otro.isFinishing());
    }

    @Test
    public void noGuardaSiFaltanDatos() {
        RegistrarResiduoActivity a = abrir(RegistrarResiduoActivity.class);
        tocar(a.findViewById(R.id.guardar));
        capturar(a, "5-registrar-errores");

        assertFalse(a.isFinishing());
        assertTrue(seVe(a, R.id.error_tipo));
        assertTrue(base.listar().isEmpty());

        tocar(tacho(a, TipoResiduo.METAL));
        escribir(a, R.id.ubicacion, "Patio");
        escribir(a, R.id.cantidad, "60000");
        tocar(a.findViewById(R.id.mas));
        tocar(a.findViewById(R.id.guardar));
        assertFalse("120000 kg es demasiado", a.isFinishing());
    }

    @Test
    public void girarElCelularNoPierdeElFormulario() {
        ActivityController<RegistrarResiduoActivity> control = Robolectric.buildActivity(RegistrarResiduoActivity.class).setup();
        tocar(tacho(control.get(), TipoResiduo.VIDRIO));
        escribir(control.get(), R.id.cantidad, "3");
        escribir(control.get(), R.id.ubicacion, "Bar");
        tocar(control.get().findViewById(R.id.mas));

        control.recreate();
        esperar();

        RegistrarResiduoActivity a = control.get();
        assertTrue(tacho(a, TipoResiduo.VIDRIO).isSelected());
        assertEquals("Total: 6 kg", texto(a, R.id.total));
        assertEquals("Bar", texto(a, R.id.ubicacion));
    }

    @Test
    public void preguntaAntesDeDescartar() {
        RegistrarResiduoActivity a = abrir(RegistrarResiduoActivity.class);
        escribir(a, R.id.cantidad, "3");
        a.getOnBackPressedDispatcher().onBackPressed();
        esperar();
        assertFalse(a.isFinishing());
        responderPregunta(DialogInterface.BUTTON_POSITIVE);
        assertTrue(a.isFinishing());
    }

    @Test
    public void laListaBuscaSinTildesYElDetalleEditaYElimina() {
        ejemplo();
        capturar(abrir(DashboardActivity.class), "2-panel");
        ListaResiduosActivity a = abrir(ListaResiduosActivity.class);
        RecyclerView lista = a.findViewById(R.id.lista);
        assertEquals(7, lista.getAdapter().getItemCount());
        capturar(a, "6-lista");
        escribir(a, R.id.buscar, "carton rosa");
        assertEquals(1, lista.getAdapter().getItemCount());
        escribir(a, R.id.buscar, "nada de nada");
        assertTrue(seVe(a, R.id.vacio));
        escribir(a, R.id.buscar, "");

        tocar(lista.getChildAt(0));
        View detalle = hoja(a, "detalle");
        capturar(detalle, "7-detalle");
        tocar(detalle.findViewById(R.id.editar));
        long id = base.listar().get(0).id();
        RegistrarResiduoActivity editar = abrir(RegistrarResiduoActivity.class, shadowOf(a).getNextStartedActivity());
        assertEquals("24", texto(editar, R.id.cantidad));
        escribir(editar, R.id.cantidad, "25");
        tocar(editar.findViewById(R.id.guardar));
        assertEquals(25, base.buscar(id).cantidad(), 0);

        tocar(lista.getChildAt(0));
        tocar(hoja(a, "detalle").findViewById(R.id.eliminar));
        responderPregunta(DialogInterface.BUTTON_NEGATIVE);
        assertEquals(7, base.listar().size());
        tocar(hoja(a, "detalle").findViewById(R.id.eliminar));
        responderPregunta(DialogInterface.BUTTON_POSITIVE);
        assertEquals(6, base.listar().size());
        assertEquals(6, lista.getAdapter().getItemCount());
    }

    @Test
    public void elReporteFiltraYSeComparte() throws Exception {
        ReportesActivity sinDatos = abrir(ReportesActivity.class);
        assertTrue(seVe(sinDatos, R.id.vacio));
        assertFalse(sinDatos.findViewById(R.id.pdf).isEnabled());

        ejemplo();
        ReportesActivity a = abrir(ReportesActivity.class);
        tocar(a.findViewById(R.id.hoy));
        assertEquals("54.25 kg y 20 L", texto(a, R.id.total));
        capturar(a, "8-reportes");

        tocar(a.findViewById(R.id.filtrar));
        View filtros = hoja(a, "filtros");
        ((TextView) filtros.findViewById(R.id.medida)).setText("Solo peso (kg)");
        ((TextView) filtros.findViewById(R.id.lugar)).setText("Oficinas");
        ((TextView) filtros.findViewById(R.id.minimo)).setText("10");
        capturar(filtros, "9-filtros");
        tocar(filtros.findViewById(R.id.aplicar));
        assertEquals("24 kg", texto(a, R.id.total));
        assertEquals("Filtrar (2)", texto(a, R.id.filtrar));

        tocar(a.findViewById(R.id.csv));
        Intent envio = shadowOf(a).getNextStartedActivity().getParcelableExtra(Intent.EXTRA_INTENT);
        assertEquals("text/csv", envio.getType());
        assertTrue((envio.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0);
        Uri archivo = envio.getParcelableExtra(Intent.EXTRA_STREAM);
        try (InputStream datos = app.getContentResolver().openInputStream(archivo)) {
            String csv = new String(datos.readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(2, csv.split("\r\n").length);
            assertTrue(csv, csv.contains("Papel y cartón,24,kg,Oficinas"));
        }
    }

    @Test
    public void laDireccionDelServidorSeRevisa() {
        ejemplo();
        SincronizarActivity a = abrir(SincronizarActivity.class);
        assertFalse(seVe(a, R.id.enviar));
        escribir(a, R.id.direccion, "no es una dirección");
        tocar(a.findViewById(R.id.guardar));
        assertEquals("", Sesion.servidor(app));

        escribir(a, R.id.direccion, "https://residuos.example.com/api");
        tocar(a.findViewById(R.id.guardar));
        assertEquals("https://residuos.example.com/api/", Sesion.servidor(app));
        assertTrue(seVe(a, R.id.enviar));
        assertEquals("7 por enviar", texto(a, R.id.cuenta));
        capturar(a, "10-envio");
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-320dpi")
    public void entraEnUnaPantallaChicaConLetraGrande() {
        RuntimeEnvironment.setFontScale(1.5f);
        ejemplo();
        for (Class<? extends Activity> pantalla : List.of(DashboardActivity.class, RegistrarResiduoActivity.class,
                ReportesActivity.class, ListaResiduosActivity.class)) {
            Activity a = abrir(pantalla);
            capturar(a, "chica-" + pantalla.getSimpleName());
        }
    }

    @Test
    @Config(qualifiers = "w873dp-h393dp-land-320dpi")
    public void entraConElCelularEchado() {
        ejemplo();
        capturar(abrir(DashboardActivity.class), "echado-panel");
        capturar(abrir(RegistrarResiduoActivity.class), "echado-registrar");
    }
}
