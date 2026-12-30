package com.edward00501.ecoresiduos.modelo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Los totales de un grupo de registros. El peso y el volumen nunca se mezclan. */
public final class Resumen {

    public static final class Total {
        public int registros;
        public double peso;
        public double volumen;

        void sumar(Residuo r) {
            registros++;
            if (r.unidad().magnitud == Unidad.Magnitud.PESO) peso += r.cantidadBase();
            else volumen += r.cantidadBase();
        }

        double en(Unidad.Magnitud magnitud) {
            return magnitud == Unidad.Magnitud.PESO ? peso : volumen;
        }

        /** Por ejemplo «12.5 kg», «40 L» o «12.5 kg y 40 L». */
        public String texto() {
            String enPeso = Cantidades.deBase(peso, Unidad.Magnitud.PESO);
            if (volumen == 0) return enPeso;
            String enVolumen = Cantidades.deBase(volumen, Unidad.Magnitud.VOLUMEN);
            return peso == 0 ? enVolumen : enPeso + " y " + enVolumen;
        }
    }

    /** Una barra del reporte. El nivel, de 0 a 1, la compara con la mayor de su magnitud. */
    public record Barra<K>(K clave, String cantidad, float nivel) {
    }

    public final List<Residuo> registros;
    public final Total total = new Total();
    /** En el orden de los contenedores; solo los tipos que tienen registros. */
    public final Map<TipoResiduo, Total> porTipo = new EnumMap<>(TipoResiduo.class);
    public final Map<String, Total> porUbicacion = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    public Resumen(List<Residuo> registros) {
        this.registros = registros;
        for (Residuo r : registros) {
            total.sumar(r);
            porTipo.computeIfAbsent(r.tipo(), t -> new Total()).sumar(r);
            porUbicacion.computeIfAbsent(r.ubicacion(), u -> new Total()).sumar(r);
        }
    }

    /** Las barras de un grupo en una sola magnitud, de mayor a menor. */
    public static <K> List<Barra<K>> barras(Map<K, Total> grupo, Unidad.Magnitud magnitud) {
        List<Map.Entry<K, Total>> filas = new ArrayList<>(grupo.entrySet());
        filas.removeIf(fila -> fila.getValue().en(magnitud) == 0);
        filas.sort((a, b) -> Double.compare(b.getValue().en(magnitud), a.getValue().en(magnitud)));
        List<Barra<K>> barras = new ArrayList<>();
        for (Map.Entry<K, Total> fila : filas) {
            double cantidad = fila.getValue().en(magnitud);
            barras.add(new Barra<>(fila.getKey(), Cantidades.deBase(cantidad, magnitud),
                    (float) (cantidad / filas.get(0).getValue().en(magnitud))));
        }
        return barras;
    }

    /** De 0 a 1, comparado con el mayor del grupo en su misma magnitud. */
    public static float nivel(Total total, Collection<Total> grupo) {
        double mayorPeso = 0;
        double mayorVolumen = 0;
        for (Total otro : grupo) {
            mayorPeso = Math.max(mayorPeso, otro.peso);
            mayorVolumen = Math.max(mayorVolumen, otro.volumen);
        }
        double nivelPeso = mayorPeso == 0 ? 0 : total.peso / mayorPeso;
        double nivelVolumen = mayorVolumen == 0 ? 0 : total.volumen / mayorVolumen;
        return (float) Math.max(nivelPeso, nivelVolumen);
    }
}
