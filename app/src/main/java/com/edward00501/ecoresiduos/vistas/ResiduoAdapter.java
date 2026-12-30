package com.edward00501.ecoresiduos.vistas;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.edward00501.ecoresiduos.R;
import com.edward00501.ecoresiduos.Sesion;
import com.edward00501.ecoresiduos.databinding.ItemResiduoBinding;
import com.edward00501.ecoresiduos.modelo.Cantidades;
import com.edward00501.ecoresiduos.modelo.Fechas;
import com.edward00501.ecoresiduos.modelo.Residuo;

import java.util.function.Consumer;

public class ResiduoAdapter extends ListAdapter<Residuo, ResiduoAdapter.Fila> {
    private final Consumer<Residuo> alTocar;

    public ResiduoAdapter(Consumer<Residuo> alTocar) {
        super(new DiffUtil.ItemCallback<>() {
            @Override
            public boolean areItemsTheSame(@NonNull Residuo a, @NonNull Residuo b) {
                return a.id() == b.id();
            }

            @Override
            public boolean areContentsTheSame(@NonNull Residuo a, @NonNull Residuo b) {
                return a.equals(b);
            }
        });
        this.alTocar = alTocar;
    }

    @NonNull
    @Override
    public Fila onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return new Fila(ItemResiduoBinding.inflate(LayoutInflater.from(padre.getContext()), padre, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Fila fila, int posicion) {
        Residuo r = getItem(posicion);
        Context contexto = fila.itemView.getContext();
        fila.vista.dibujo.setColor(ContextCompat.getColor(contexto, r.tipo().color));
        fila.vista.tipo.setText(r.tipo().nombre);
        fila.vista.detalle.setText(contexto.getString(R.string.lista_detalle,
                Fechas.cercana(contexto, r.fecha()), r.ubicacion()));
        fila.vista.cantidad.setText(Cantidades.con(r.cantidad(), r.unidad()));
        // Sin servidor no hay nada que esperar.
        boolean falta = !r.enviado() && !Sesion.servidor(contexto).isEmpty();
        fila.vista.pendiente.setVisibility(falta ? View.VISIBLE : View.GONE);
        fila.itemView.setOnClickListener(v -> alTocar.accept(r));
    }

    public static class Fila extends RecyclerView.ViewHolder {
        final ItemResiduoBinding vista;

        Fila(ItemResiduoBinding vista) {
            super(vista.getRoot());
            this.vista = vista;
        }
    }
}
