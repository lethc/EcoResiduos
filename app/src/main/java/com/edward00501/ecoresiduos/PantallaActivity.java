package com.edward00501.ecoresiduos;

import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.snackbar.Snackbar;

/** Lo común a todas las pantallas. */
abstract class PantallaActivity extends AppCompatActivity {

    /** Muestra el contenido sin que lo tapen las barras del sistema, la cámara ni el teclado. */
    protected void mostrar(View contenido) {
        EdgeToEdge.enable(this);
        setContentView(contenido);
        ViewCompat.setOnApplyWindowInsetsListener(contenido, (vista, bordes) -> {
            Insets b = bordes.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            vista.setPadding(b.left, b.top, b.right, b.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    protected void conVolver(MaterialToolbar barra) {
        barra.setNavigationIcon(R.drawable.ic_volver);
        barra.setNavigationContentDescription(R.string.volver);
        barra.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    protected void avisar(View vista, CharSequence texto) {
        Snackbar.make(vista, texto, Snackbar.LENGTH_LONG).show();
    }

    /** Muestra el aviso encima de un botón, para no taparlo. */
    protected void avisarSobre(View boton, CharSequence texto) {
        Snackbar.make(boton, texto, Snackbar.LENGTH_LONG).setAnchorView(boton).show();
    }
}
