package com.edward00501.ecoresiduos;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.edward00501.ecoresiduos.api.SincronizarWorker;
import com.edward00501.ecoresiduos.database.DatabaseHelper;
import com.edward00501.ecoresiduos.databinding.FragmentDetalleResiduoBinding;
import com.edward00501.ecoresiduos.modelo.Cantidades;
import com.edward00501.ecoresiduos.modelo.Fechas;
import com.edward00501.ecoresiduos.modelo.Residuo;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** La hoja con todos los datos de un registro. Avisa a la pantalla si se eligió editar o eliminar. */
public class DetalleResiduoFragment extends BottomSheetDialogFragment {
    public static final String RESULTADO = "detalle";
    /** En el resultado: el registro que se quiere editar, o 0 si se eliminó. */
    public static final String EDITAR = "editar";
    private static final String ID = "id";

    public static DetalleResiduoFragment de(long id) {
        Bundle datos = new Bundle();
        datos.putLong(ID, id);
        DetalleResiduoFragment fragmento = new DetalleResiduoFragment();
        fragmento.setArguments(datos);
        return fragmento;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup padre, @Nullable Bundle estado) {
        FragmentDetalleResiduoBinding vista = FragmentDetalleResiduoBinding.inflate(inflador, padre, false);
        Residuo r = DatabaseHelper.de(requireContext()).buscar(requireArguments().getLong(ID));
        if (r == null) {
            dismiss();
            return vista.getRoot();
        }

        vista.dibujo.setColor(ContextCompat.getColor(requireContext(), r.tipo().color));
        vista.tipo.setText(r.tipo().nombre);
        vista.cantidad.setText(Cantidades.con(r.cantidad(), r.unidad()));
        vista.lugar.setText(r.ubicacion());
        vista.fecha.setText(Fechas.completa(requireContext(), r.fecha()));
        vista.trabajador.setText(r.trabajador());
        vista.observaciones.setText(r.observaciones());
        vista.filaObservaciones.setVisibility(r.observaciones().isEmpty() ? View.GONE : View.VISIBLE);
        vista.filaEnvio.setVisibility(Sesion.servidor(requireContext()).isEmpty() ? View.GONE : View.VISIBLE);
        vista.envio.setText(r.enviado() ? R.string.estado_enviado : R.string.estado_pendiente);
        vista.codigo.setText(r.codigo());

        vista.editar.setOnClickListener(v -> terminar(r.id()));
        vista.eliminar.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.eliminar_titulo)
                .setMessage(getString(R.string.eliminar_texto,
                        getString(r.tipo().nombre), Cantidades.con(r.cantidad(), r.unidad())))
                .setPositiveButton(R.string.detalle_eliminar, (d, b) -> {
                    DatabaseHelper.de(requireContext()).eliminar(r.id());
                    SincronizarWorker.programar(requireContext());
                    terminar(0);
                })
                .setNegativeButton(R.string.cancelar, null)
                .show());
        return vista.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();
        // Abierta del todo, para que los botones se vean también con el celular echado.
        BottomSheetBehavior.from((View) requireView().getParent()).setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private void terminar(long editar) {
        Bundle datos = new Bundle();
        datos.putLong(EDITAR, editar);
        getParentFragmentManager().setFragmentResult(RESULTADO, datos);
        dismiss();
    }
}
