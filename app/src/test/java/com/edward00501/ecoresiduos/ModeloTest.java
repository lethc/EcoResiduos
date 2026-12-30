package com.edward00501.ecoresiduos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.edward00501.ecoresiduos.modelo.Cantidades;
import com.edward00501.ecoresiduos.modelo.Filtro;
import com.edward00501.ecoresiduos.modelo.Residuo;
import com.edward00501.ecoresiduos.modelo.Resumen;
import com.edward00501.ecoresiduos.modelo.TipoResiduo;
import com.edward00501.ecoresiduos.modelo.Unidad;

import org.junit.Test;

import java.time.LocalDate;
import java.util.List;

public class ModeloTest {
    private static final LocalDate DIA = LocalDate.of(2026, 9, 14);

    private static Residuo residuo(TipoResiduo tipo, double cantidad, Unidad unidad, String lugar) {
        return new Residuo(1, "c", tipo, cantidad, unidad, DIA, lugar, "", "Rosa", 1, false);
    }

    @Test
    public void leeCantidadesConPuntoOComa() {
        assertEquals(12.5, Cantidades.leer("12.5"), 0);
        assertEquals(12.5, Cantidades.leer(" 12,5 "), 0);
        assertEquals(0.5, Cantidades.leer(".5"), 0);
        for (String mal : new String[]{"", "0", "0.0001", "-3", "1.2.3", "1,234.5", "abc", "100001", "."}) {
            assertTrue(mal, Double.isNaN(Cantidades.leer(mal)));
        }
    }

    @Test
    public void multiplicaSinErroresDeDecimales() {
        assertEquals(0.3, Cantidades.total(0.1, 3), 0);
        assertEquals("1,234.5 kg", Cantidades.con(Cantidades.total(411.5, 3), Unidad.KG));
        assertEquals("1234.5", Cantidades.paraEditar(1234.5));
    }

    @Test
    public void sumaPesoYVolumenPorSeparado() {
        Resumen r = new Resumen(List.of(
                residuo(TipoResiduo.PAPEL, 500, Unidad.G, "Oficinas"),
                residuo(TipoResiduo.PAPEL, 2, Unidad.T, "oficinas"),
                residuo(TipoResiduo.PELIGROSO, 0.02, Unidad.M3, "Taller")));

        assertEquals("2,000.5 kg y 20 L", r.total.texto());
        assertEquals("2,000.5 kg", r.porTipo.get(TipoResiduo.PAPEL).texto());
        assertEquals("20 L", r.porTipo.get(TipoResiduo.PELIGROSO).texto());
        assertEquals("El lugar no distingue mayúsculas", 2, r.porUbicacion.size());
    }

    @Test
    public void lasBarrasComparanKilosConKilosYLitrosConLitros() {
        Resumen r = new Resumen(List.of(
                residuo(TipoResiduo.PAPEL, 10, Unidad.KG, "A"),
                residuo(TipoResiduo.PELIGROSO, 40, Unidad.KG, "A"),
                residuo(TipoResiduo.PELIGROSO, 5, Unidad.L, "A")));

        assertEquals(List.of(new Resumen.Barra<>(TipoResiduo.PELIGROSO, "40 kg", 1),
                        new Resumen.Barra<>(TipoResiduo.PAPEL, "10 kg", 0.25f)),
                Resumen.barras(r.porTipo, Unidad.Magnitud.PESO));
        assertEquals(List.of(new Resumen.Barra<>(TipoResiduo.PELIGROSO, "5 L", 1)),
                Resumen.barras(r.porTipo, Unidad.Magnitud.VOLUMEN));
    }

    @Test
    public void filtraPorFechaTipoLugarYCantidad() {
        Residuo r = residuo(TipoResiduo.METAL, 500, Unidad.G, "Taller");
        Filtro dia = Filtro.entre(DIA, DIA);
        assertTrue(dia.acepta(r));
        assertFalse(Filtro.entre(DIA.plusDays(1), DIA.plusDays(2)).acepta(r));
        assertFalse(new Filtro(DIA, DIA, TipoResiduo.PAPEL, null, null, 0).acepta(r));
        assertTrue(new Filtro(DIA, DIA, null, "TALLER", null, 0).acepta(r));
        assertTrue(new Filtro(DIA, DIA, null, null, Unidad.Magnitud.PESO, 0.5).acepta(r));
        assertFalse(new Filtro(DIA, DIA, null, null, Unidad.Magnitud.PESO, 0.6).acepta(r));
        assertFalse(new Filtro(DIA, DIA, null, null, Unidad.Magnitud.VOLUMEN, 0).acepta(r));
    }
}
