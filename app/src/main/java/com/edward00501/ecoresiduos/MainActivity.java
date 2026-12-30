package com.edward00501.ecoresiduos;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import com.edward00501.ecoresiduos.database.DatabaseHelper;
import com.edward00501.ecoresiduos.databinding.ActivityMainBinding;
import com.google.android.material.chip.Chip;

import java.util.List;

/** Pregunta quién va a registrar. Si ya se sabe, pasa directo al panel. */
public class MainActivity extends PantallaActivity {
    private ActivityMainBinding vista;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        if (!Sesion.trabajador(this).isEmpty()) {
            abrirPanel();
            return;
        }

        vista = ActivityMainBinding.inflate(getLayoutInflater());
        mostrar(vista.getRoot());
        vista.empezar.setOnClickListener(v -> empezar());
        vista.nombre.setOnEditorActionListener((v, accion, tecla) -> {
            if (accion != EditorInfo.IME_ACTION_DONE) return false;
            empezar();
            return true;
        });

        List<String> anteriores = DatabaseHelper.de(this).trabajadores();
        vista.anteriores.setVisibility(anteriores.isEmpty() ? View.GONE : View.VISIBLE);
        for (String nombre : anteriores) {
            Chip chip = new Chip(this);
            chip.setText(nombre);
            chip.setTextAppearance(R.style.Texto);
            chip.setMinHeight(getResources().getDimensionPixelSize(R.dimen.toque));
            chip.setOnClickListener(v -> entrar(nombre));
            vista.nombres.addView(chip);
        }
    }

    private void empezar() {
        String nombre = String.valueOf(vista.nombre.getText()).trim().replaceAll("\\s+", " ");
        boolean completo = nombre.matches("\\S*\\p{L}\\S* .*\\p{L}.*");
        vista.campoNombre.setError(completo ? null : getString(R.string.ingreso_error));
        if (completo) entrar(DatabaseHelper.de(this).registrarTrabajador(nombre));
    }

    private void entrar(String nombre) {
        Sesion.entrar(this, nombre);
        abrirPanel();
    }

    private void abrirPanel() {
        startActivity(new Intent(this, DashboardActivity.class));
        finish();
    }
}
