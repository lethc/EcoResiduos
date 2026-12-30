package com.edward00501.ecoresiduos;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.edward00501.ecoresiduos.database.DatabaseHelper;
import com.edward00501.ecoresiduos.databinding.ActivityListaResiduosBinding;
import com.edward00501.ecoresiduos.modelo.Residuo;
import com.edward00501.ecoresiduos.vistas.AlEscribir;
import com.edward00501.ecoresiduos.vistas.ResiduoAdapter;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Todos los registros, del más reciente al más antiguo. Al tocar uno se abre su detalle. */
public class ListaResiduosActivity extends PantallaActivity {
    private ActivityListaResiduosBinding vista;
    private ResiduoAdapter adaptador;

    private final ActivityResultLauncher<Intent> editar = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() == RESULT_OK) {
                    avisar(vista.getRoot(), getString(R.string.editar_guardado));
                }
            });

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        vista = ActivityListaResiduosBinding.inflate(getLayoutInflater());
        mostrar(vista.getRoot());
        conVolver(vista.barra);

        adaptador = new ResiduoAdapter(r ->
                DetalleResiduoFragment.de(r.id()).show(getSupportFragmentManager(), "detalle"));
        vista.lista.setLayoutManager(new LinearLayoutManager(this));
        vista.lista.setAdapter(adaptador);
        vista.buscar.addTextChangedListener(new AlEscribir(this::cargar));

        // Lo que se eligió en el detalle.
        getSupportFragmentManager().setFragmentResultListener(DetalleResiduoFragment.RESULTADO, this, (clave, datos) -> {
            long id = datos.getLong(DetalleResiduoFragment.EDITAR);
            if (id != 0) {
                editar.launch(RegistrarResiduoActivity.editar(this, id));
            } else {
                cargar();
                avisar(vista.getRoot(), getString(R.string.eliminado));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        List<Residuo> todos = DatabaseHelper.de(this).listar();
        String[] palabras = simple(String.valueOf(vista.buscar.getText())).trim().split("\\s+");
        List<Residuo> encontrados = todos.stream().filter(r -> {
            String texto = simple(getString(r.tipo().nombre) + " " + r.ubicacion() + " " + r.trabajador() + " " + r.observaciones());
            for (String palabra : palabras) {
                if (!texto.contains(palabra)) return false;
            }
            return true;
        }).collect(Collectors.toList());

        adaptador.submitList(encontrados);
        vista.campoBuscar.setVisibility(todos.isEmpty() ? View.GONE : View.VISIBLE);
        vista.vacio.setVisibility(encontrados.isEmpty() ? View.VISIBLE : View.GONE);
        vista.vacioTitulo.setText(todos.isEmpty() ? R.string.lista_vacia_titulo : R.string.lista_nada_titulo);
        vista.vacioTexto.setText(todos.isEmpty() ? R.string.lista_vacia_texto : R.string.lista_nada_texto);
    }

    /** Sin tildes ni mayúsculas, para buscar más fácil. */
    private static String simple(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
