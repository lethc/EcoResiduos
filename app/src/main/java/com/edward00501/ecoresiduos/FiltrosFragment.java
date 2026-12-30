package com.edward00501.ecoresiduos;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.edward00501.ecoresiduos.database.DatabaseHelper;
import com.edward00501.ecoresiduos.databinding.FragmentFiltrosBinding;
import com.edward00501.ecoresiduos.modelo.Cantidades;
import com.edward00501.ecoresiduos.modelo.Filtro;
import com.edward00501.ecoresiduos.modelo.TipoResiduo;
import com.edward00501.ecoresiduos.modelo.Unidad;
import com.edward00501.ecoresiduos.reportes.ReporteViewModel;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.ArrayList;
import java.util.List;

/** La hoja para filtrar el reporte por tipo de residuo, lugar y cantidad. */
public class FiltrosFragment extends BottomSheetDialogFragment {
    private FragmentFiltrosBinding vista;
    private ReporteViewModel modelo;
    private List<String> tipos;
    private List<String> lugares;
    private List<String> medidas;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup padre, @Nullable Bundle estado) {
        vista = FragmentFiltrosBinding.inflate(inflador, padre, false);
        modelo = new ViewModelProvider(requireActivity()).get(ReporteViewModel.class);

        // En cada lista, la primera opción es la que no filtra.
        tipos = new ArrayList<>(List.of(getString(R.string.filtros_todos)));
        for (TipoResiduo tipo : TipoResiduo.values()) tipos.add(getString(tipo.nombre));
        lugares = new ArrayList<>(List.of(getString(R.string.filtros_todos)));
        lugares.addAll(DatabaseHelper.de(requireContext()).ubicaciones());
        medidas = List.of(getString(R.string.filtros_todas),
                getString(R.string.filtros_peso), getString(R.string.filtros_volumen));
        opciones(vista.tipo, tipos);
        opciones(vista.lugar, lugares);
        opciones(vista.medida, medidas);
        return vista.getRoot();
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle estado) {
        super.onViewStateRestored(estado);
        if (estado == null) {
            Filtro f = modelo.filtro.getValue();
            vista.tipo.setText(tipos.get(f.tipo() == null ? 0 : f.tipo().ordinal() + 1), false);
            vista.lugar.setText(f.ubicacion() == null ? lugares.get(0) : f.ubicacion(), false);
            vista.medida.setText(medidas.get(f.magnitud() == null ? 0 : f.magnitud().ordinal() + 1), false);
            vista.minimo.setText(f.minimo() > 0 ? Cantidades.paraEditar(f.minimo()) : "");
        }
        mostrarMinimo();
        vista.medida.setOnItemClickListener((lista, v, posicion, id) -> mostrarMinimo());
        vista.aplicar.setOnClickListener(v -> aplicar());
        vista.quitar.setOnClickListener(v -> {
            Filtro f = modelo.filtro.getValue();
            modelo.filtro.setValue(Filtro.entre(f.desde(), f.hasta()));
            dismiss();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        BottomSheetBehavior.from((View) requireView().getParent()).setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private void opciones(MaterialAutoCompleteTextView campo, List<String> valores) {
        campo.setAdapter(new ArrayAdapter<>(requireContext(), R.layout.item_opcion, valores));
    }

    @Nullable
    private Unidad.Magnitud magnitud() {
        int posicion = medidas.indexOf(vista.medida.getText().toString());
        return posicion <= 0 ? null : Unidad.Magnitud.values()[posicion - 1];
    }

    /** La cantidad mínima solo tiene sentido si se sabe si es en kilogramos o en litros. */
    private void mostrarMinimo() {
        Unidad.Magnitud magnitud = magnitud();
        vista.campoMinimo.setVisibility(magnitud == null ? View.GONE : View.VISIBLE);
        vista.campoMinimo.setSuffixText(magnitud == Unidad.Magnitud.VOLUMEN ? "L" : "kg");
    }

    private void aplicar() {
        Unidad.Magnitud magnitud = magnitud();
        String escrito = String.valueOf(vista.minimo.getText()).trim();
        double minimo = 0;
        if (magnitud != null && !escrito.isEmpty()) {
            minimo = Cantidades.leer(escrito);
            if (Double.isNaN(minimo)) {
                vista.campoMinimo.setError(getString(R.string.filtros_minimo_error));
                return;
            }
        }
        int tipo = tipos.indexOf(vista.tipo.getText().toString());
        String lugar = vista.lugar.getText().toString();
        Filtro f = modelo.filtro.getValue();
        modelo.filtro.setValue(new Filtro(f.desde(), f.hasta(),
                tipo <= 0 ? null : TipoResiduo.values()[tipo - 1],
                lugar.equals(lugares.get(0)) ? null : lugar, magnitud, minimo));
        dismiss();
    }
}
