package com.edward00501.ecoresiduos;

import android.app.Activity;
import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;

import androidx.work.Configuration;
import androidx.work.testing.SynchronousExecutor;
import androidx.work.testing.WorkManagerTestInitHelper;

import com.edward00501.ecoresiduos.database.DatabaseHelper;
import com.edward00501.ecoresiduos.modelo.TipoResiduo;
import com.edward00501.ecoresiduos.modelo.Unidad;

import org.junit.After;
import org.junit.Before;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;

/** Cada prueba empieza con la app recién instalada y una trabajadora ya identificada. */
@RunWith(RobolectricTestRunner.class)
public abstract class Base {
    static final String ROSA = "Rosa Pérez";
    protected Application app;
    protected DatabaseHelper base;

    @Before
    public void preparar() {
        app = RuntimeEnvironment.getApplication();
        WorkManagerTestInitHelper.initializeTestWorkManager(app,
                new Configuration.Builder().setExecutor(new SynchronousExecutor()).build());
        base = DatabaseHelper.de(app);
        Sesion.entrar(app, base.registrarTrabajador(ROSA));
    }

    @After
    public void limpiar() {
        DatabaseHelper.cerrar();
    }

    protected long agregar(TipoResiduo tipo, double cantidad, Unidad unidad, LocalDate fecha, String lugar) {
        return base.agregar(tipo, cantidad, unidad, fecha, lugar, "", ROSA);
    }

    protected void ejemplo() {
        LocalDate hoy = LocalDate.now();
        base.agregar(TipoResiduo.NO_APROVECHABLE, 9.2, Unidad.KG, hoy.minusDays(1), "Comedor", "", ROSA);
        base.agregar(TipoResiduo.VIDRIO, 6, Unidad.KG, hoy.minusDays(1), "Laboratorio", "", "Luis Ramos");
        base.agregar(TipoResiduo.PELIGROSO, 4.5, Unidad.KG, hoy, "Taller de mantenimiento", "Trapos con aceite", "Luis Ramos");
        base.agregar(TipoResiduo.PELIGROSO, 20, Unidad.L, hoy, "Taller de mantenimiento", "Aceite usado", "Luis Ramos");
        base.agregar(TipoResiduo.ORGANICO, 18.5, Unidad.KG, hoy, "Comedor", "", ROSA);
        base.agregar(TipoResiduo.PLASTICO, 7.25, Unidad.KG, hoy, "Oficinas", "", ROSA);
        base.agregar(TipoResiduo.PAPEL, 24, Unidad.KG, hoy, "Oficinas", "Cajas de archivo", ROSA);
    }

    protected static void esperar() {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    protected static void tocar(View vista) {
        if (!vista.performClick()) throw new AssertionError("No responde al toque: " + vista);
        esperar();
    }

    /** Guarda una imagen de la pantalla si se pidió con CAPTURAS. */
    protected static void capturar(Activity pantalla, String nombre) {
        capturar(pantalla.getWindow().getDecorView(), nombre);
    }

    protected static void capturar(View vista, String nombre) {
        esperar();
        if (System.getProperty("capturas") == null) return;
        Bitmap imagen = Bitmap.createBitmap(vista.getWidth(), vista.getHeight(), Bitmap.Config.ARGB_8888);
        vista.draw(new Canvas(imagen));
        guardar(imagen, nombre);
    }

    protected static void guardar(Bitmap imagen, String nombre) {
        String carpeta = System.getProperty("capturas");
        if (carpeta == null) return;
        try (FileOutputStream salida = new FileOutputStream(new File(carpeta, nombre + ".png"))) {
            imagen.compress(Bitmap.CompressFormat.PNG, 100, salida);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }
}
