package com.edward00501.ecoresiduos.vistas;

import android.content.Context;
import android.content.res.Configuration;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.edward00501.ecoresiduos.R;
import com.edward00501.ecoresiduos.databinding.ItemTachoBinding;
import com.edward00501.ecoresiduos.modelo.Resumen;
import com.edward00501.ecoresiduos.modelo.TipoResiduo;

import java.util.EnumMap;
import java.util.Map;

/**
 * Los siete contenedores juntos. En el panel muestran cuánto se recolectó de cada tipo; en el
 * formulario sirven para elegir uno.
 */
public class TachosView extends LinearLayout {
    public interface AlTocar {
        void tocar(TipoResiduo tipo);
    }

    private final Map<TipoResiduo, ItemTachoBinding> tachos = new EnumMap<>(TipoResiduo.class);

    public TachosView(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        setOrientation(VERTICAL);
        int columnas = columnas();
        LinearLayout fila = null;
        for (TipoResiduo tipo : TipoResiduo.values()) {
            if (tipo.ordinal() % columnas == 0) fila = fila();
            ItemTachoBinding tacho = ItemTachoBinding.inflate(LayoutInflater.from(contexto), fila, true);
            tacho.dibujo.setColor(ContextCompat.getColor(contexto, tipo.color));
            tacho.nombre.setText(tipo.nombre);
            tacho.getRoot().setContentDescription(contexto.getString(
                    R.string.tacho_descripcion, contexto.getString(tipo.nombre), contexto.getString(tipo.nombreColor)));
            tacho.getRoot().setTag(tipo);
            tachos.put(tipo, tacho);
        }
    }

    /** Cuántos entran en una fila sin partir sus nombres, según la pantalla y el tamaño de letra elegido. */
    private int columnas() {
        Configuration pantalla = getResources().getConfiguration();
        float ancho = pantalla.screenWidthDp / pantalla.fontScale;
        return ancho >= 640 ? 7 : ancho >= 340 ? 4 : ancho >= 270 ? 3 : 2;
    }

    private LinearLayout fila() {
        LinearLayout fila = new LinearLayout(getContext());
        fila.setOrientation(HORIZONTAL);
        addView(fila, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        return fila;
    }

    public void alTocar(AlTocar accion) {
        tachos.forEach((tipo, tacho) -> tacho.getRoot().setOnClickListener(v -> accion.tocar(tipo)));
    }

    /** Llena cada contenedor según lo recolectado. */
    public void mostrar(Resumen resumen) {
        tachos.forEach((tipo, tacho) -> {
            Resumen.Total total = resumen.porTipo.get(tipo);
            String valor = total == null ? "0" : total.texto().replace(" y ", "\n");
            tacho.dibujo.setNivel(total == null ? 0 : Resumen.nivel(total, resumen.porTipo.values()));
            tacho.valor.setText(valor);
            tacho.valor.setVisibility(VISIBLE);
            tacho.getRoot().setContentDescription(getContext().getString(R.string.tacho_descripcion_valor,
                    getContext().getString(tipo.nombre), getContext().getString(tipo.nombreColor),
                    total == null ? "0" : total.texto()));
        });
    }

    /** Marca uno como elegido; con null, ninguno. */
    public void elegir(@Nullable TipoResiduo elegido) {
        tachos.forEach((tipo, tacho) -> tacho.getRoot().setSelected(tipo == elegido));
    }

    /** Hace que los lectores de pantalla digan que hay que elegir uno. */
    public void comoOpciones() {
        for (ItemTachoBinding tacho : tachos.values()) {
            tacho.getRoot().setAccessibilityDelegate(new AccessibilityDelegate() {
                @Override
                public void onInitializeAccessibilityNodeInfo(@NonNull View v, @NonNull AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(v, info);
                    info.setClassName("android.widget.RadioButton");
                    info.setCheckable(true);
                    info.setChecked(v.isSelected());
                }
            });
        }
    }
}
