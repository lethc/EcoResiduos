package com.edward00501.ecoresiduos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.work.testing.WorkManagerTestInitHelper;

import com.edward00501.ecoresiduos.api.Sincronizador;
import com.edward00501.ecoresiduos.api.Sincronizador.Estado;
import com.edward00501.ecoresiduos.api.SincronizarWorker;
import com.edward00501.ecoresiduos.modelo.TipoResiduo;
import com.edward00501.ecoresiduos.modelo.Unidad;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.time.LocalDate;

import mockwebserver3.Dispatcher;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;

public class SincronizadorTest extends Base {
    private final MockWebServer servidor = new MockWebServer();

    @Before
    public void encender() throws Exception {
        servidor.start();
        Sesion.ponerServidor(app, servidor.url("/api/").toString());
    }

    @After
    public void apagar() {
        servidor.close();
    }

    private void responder(int codigo) {
        servidor.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest pedido) {
                if (codigo != 200) return new MockResponse.Builder().code(codigo).build();
                if (pedido.getMethod().equals("DELETE")) return new MockResponse.Builder().code(204).build();
                // Como el servidor de ejemplo, devuelve el registro que recibió.
                return new MockResponse.Builder().code(201).body(pedido.getBody().utf8()).build();
            }
        });
    }

    private long uno() {
        return base.agregar(TipoResiduo.PELIGROSO, 0.02, Unidad.M3, LocalDate.of(2026, 9, 14), "Taller", "Aceite", ROSA);
    }

    @Test
    public void enviaTodosLosDatos() throws Exception {
        responder(200);
        long id = uno();

        assertEquals(new Sincronizador.Resultado(Estado.COMPLETO, 1), Sincronizador.sincronizar(app));

        RecordedRequest pedido = servidor.takeRequest();
        assertEquals("POST /api/residuos", pedido.getMethod() + " " + pedido.getUrl().encodedPath());
        JSONObject r = new JSONObject(pedido.getBody().utf8());
        assertEquals(base.buscar(id).codigo(), r.getString("codigo"));
        assertEquals("peligroso", r.getString("tipo"));
        assertEquals(0.02, r.getDouble("cantidad"), 0);
        assertEquals("m³", r.getString("unidad"));
        assertEquals("2026-09-14", r.getString("fecha"));
        assertEquals("Taller", r.getString("ubicacion"));
        assertEquals("Aceite", r.getString("observaciones"));
        assertEquals(ROSA, r.getString("trabajador"));
        assertTrue(base.buscar(id).enviado());

        // La segunda vez no hay nada que enviar.
        assertEquals(new Sincronizador.Resultado(Estado.COMPLETO, 0), Sincronizador.sincronizar(app));
        assertEquals(1, servidor.getRequestCount());
    }

    @Test
    public void borraTambienEnElServidor() throws Exception {
        responder(200);
        String codigo = base.buscar(uno()).codigo();
        base.eliminar(1);

        assertEquals(Estado.COMPLETO, Sincronizador.sincronizar(app).estado());

        assertEquals("DELETE /api/residuos/" + codigo, linea(servidor.takeRequest()));
        assertEquals(0, base.cuantosFaltanEnviar());
    }

    private static String linea(RecordedRequest pedido) {
        return pedido.getMethod() + " " + pedido.getUrl().encodedPath();
    }

    @Test
    public void siElServidorFallaNoPierdeNada() {
        uno();
        responder(503);
        assertEquals(Estado.FALLO_SERVIDOR, Sincronizador.sincronizar(app).estado());
        responder(400);
        assertEquals(Estado.RECHAZADO, Sincronizador.sincronizar(app).estado());
        servidor.close();
        assertEquals(Estado.SIN_CONEXION, Sincronizador.sincronizar(app).estado());
        assertEquals(1, base.cuantosFaltanEnviar());
    }

    @Test
    public void noConfundeOtraPaginaWebConElServidor() {
        uno();
        for (String cuerpo : new String[]{"<html>Hola</html>", "{}", "[]", ""}) {
            servidor.setDispatcher(new Dispatcher() {
                @Override
                public MockResponse dispatch(RecordedRequest pedido) {
                    return new MockResponse.Builder().body(cuerpo).build();
                }
            });
            assertTrue(cuerpo, Sincronizador.sincronizar(app).estado() != Estado.COMPLETO);
        }
        assertEquals(1, base.cuantosFaltanEnviar());
    }

    @Test
    public void sinDireccionNoHaceNada() {
        Sesion.ponerServidor(app, "");
        uno();
        assertEquals(new Sincronizador.Resultado(Estado.SIN_SERVIDOR, 0), Sincronizador.sincronizar(app));
    }

    @Test
    public void seEnviaSoloCuandoHayConexion() throws Exception {
        responder(200);
        uno();
        SincronizarWorker.programar(app);
        WorkManager trabajos = WorkManager.getInstance(app);
        WorkInfo pedido = trabajos.getWorkInfosForUniqueWork(SincronizarWorker.TRABAJO).get().get(0);
        assertEquals("Sin conexión espera", 1, base.cuantosFaltanEnviar());

        WorkManagerTestInitHelper.getTestDriver(app).setAllConstraintsMet(pedido.getId());

        assertEquals(WorkInfo.State.SUCCEEDED, trabajos.getWorkInfoById(pedido.getId()).get().getState());
        assertEquals(0, base.cuantosFaltanEnviar());
    }
}
