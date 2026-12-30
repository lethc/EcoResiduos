package com.edward00501.ecoresiduos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.edward00501.ecoresiduos.database.DatabaseHelper;
import com.edward00501.ecoresiduos.modelo.Filtro;
import com.edward00501.ecoresiduos.modelo.Residuo;
import com.edward00501.ecoresiduos.modelo.TipoResiduo;
import com.edward00501.ecoresiduos.modelo.Unidad;

import org.junit.Test;

import java.time.LocalDate;
import java.util.List;

public class DatabaseHelperTest extends Base {
    private static final LocalDate DIA = LocalDate.of(2026, 9, 14);

    @Test
    public void conservaLosDatosAlCerrarLaApp() {
        long id = base.agregar(TipoResiduo.METAL, 3.75, Unidad.T, DIA, "Patio; 'norte'", "Nota", ROSA);
        DatabaseHelper.cerrar();
        base = DatabaseHelper.de(app);

        Residuo r = base.buscar(id);
        assertEquals(TipoResiduo.METAL, r.tipo());
        assertEquals(3.75, r.cantidad(), 0);
        assertEquals(Unidad.T, r.unidad());
        assertEquals(DIA, r.fecha());
        assertEquals("Patio; 'norte'", r.ubicacion());
        assertEquals("Nota", r.observaciones());
        assertEquals(ROSA, r.trabajador());
        assertFalse(r.enviado());
    }

    @Test
    public void ordenaDelMasRecienteYFiltraPorFecha() {
        agregar(TipoResiduo.PAPEL, 1, Unidad.KG, DIA, "A");
        agregar(TipoResiduo.PAPEL, 2, Unidad.KG, DIA.plusDays(2), "B");
        agregar(TipoResiduo.PAPEL, 3, Unidad.KG, DIA.plusDays(1), "C");

        assertEquals(List.of("B", "C", "A"), base.listar().stream().map(Residuo::ubicacion).toList());
        assertEquals(2, base.listar(Filtro.entre(DIA, DIA.plusDays(1))).size());
        assertEquals("El último usado va primero", "C", base.ubicaciones().get(0));
    }

    @Test
    public void editarVuelveAPedirElEnvio() {
        long id = agregar(TipoResiduo.PAPEL, 1, Unidad.KG, DIA, "A");
        base.marcarEnviado(base.buscar(id));
        assertTrue(base.buscar(id).enviado());

        base.actualizar(id, TipoResiduo.VIDRIO, 2, Unidad.KG, DIA, "A", "");

        assertFalse(base.buscar(id).enviado());
        assertEquals(1, base.cuantosFaltanEnviar());
    }

    @Test
    public void noDaPorEnviadoLoQueCambioMientrasSeEnviaba() {
        long id = agregar(TipoResiduo.PAPEL, 1, Unidad.KG, DIA, "A");
        Residuo enviandose = base.buscar(id);
        base.actualizar(id, TipoResiduo.PAPEL, 5, Unidad.KG, DIA, "A", "");

        base.marcarEnviado(enviandose);

        assertFalse(base.buscar(id).enviado());
    }

    @Test
    public void eliminarLoOcultaPeroRecuerdaAvisarAlServidor() {
        long id = agregar(TipoResiduo.PAPEL, 1, Unidad.KG, DIA, "A");
        base.eliminar(id);

        assertNull(base.buscar(id));
        assertTrue(base.listar().isEmpty());
        assertTrue(base.ubicaciones().isEmpty());
        assertEquals(1, base.porBorrarEnServidor().size());
        base.olvidar(base.porBorrarEnServidor().get(0));
        assertEquals(0, base.cuantosFaltanEnviar());
    }

    @Test
    public void noRepiteTrabajadores() {
        assertEquals(ROSA, base.registrarTrabajador("rosa PÉREZ".replace("É", "é")));
        assertEquals(1, base.trabajadores().size());
    }
}
