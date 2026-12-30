package com.edward00501.ecoresiduos;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;

import com.edward00501.ecoresiduos.api.SincronizarWorker;
import com.edward00501.ecoresiduos.database.DatabaseHelper;
import com.edward00501.ecoresiduos.databinding.ActivityDashboardBinding;
import com.edward00501.ecoresiduos.modelo.Filtro;
import com.edward00501.ecoresiduos.modelo.Resumen;
import com.edward00501.ecoresiduos.modelo.TipoResiduo;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/** El panel: lo recolectado en la semana y el acceso a todo lo demás. */
public class DashboardActivity extends PantallaActivity {
    private ActivityDashboardBinding vista;

    private final ActivityResultLauncher<Intent> registrar = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() == RESULT_OK) {
                    avisarSobre(vista.registrar, getString(R.string.registrar_guardado));
                }
            });

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        vista = ActivityDashboardBinding.inflate(getLayoutInflater());
        mostrar(vista.getRoot());

        vista.saludo.setText(getString(R.string.panel_saludo, Sesion.trabajador(this).split(" ")[0]));
        vista.accesos.setClipToOutline(true);
        vista.tachos.alTocar(this::registrar);
        vista.registrar.setOnClickListener(v -> registrar(null));
        vista.registros.setOnClickListener(v -> startActivity(new Intent(this, ListaResiduosActivity.class)));
        vista.reportes.setOnClickListener(v -> startActivity(new Intent(this, ReportesActivity.class)));
        vista.envio.setOnClickListener(v -> startActivity(new Intent(this, SincronizarActivity.class)));
        vista.cambiar.setOnClickListener(v -> {
            Sesion.salir(this);
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
        if (estado == null) SincronizarWorker.programar(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        LocalDate hoy = LocalDate.now();
        LocalDate lunes = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        DatabaseHelper base = DatabaseHelper.de(this);
        Resumen semana = new Resumen(base.listar(Filtro.entre(lunes, hoy)));

        vista.total.setText(semana.total.texto());
        vista.cuantos.setText(getResources().getQuantityString(
                R.plurals.registros, semana.total.registros, semana.total.registros));
        vista.tachos.mostrar(semana);

        int faltan = base.cuantosFaltanEnviar();
        if (Sesion.servidor(this).isEmpty()) vista.estadoEnvio.setText(R.string.panel_envio_sin);
        else if (faltan == 0) vista.estadoEnvio.setText(R.string.panel_envio_listo);
        else vista.estadoEnvio.setText(getResources().getQuantityString(R.plurals.por_enviar, faltan, faltan));
    }

    private void registrar(@Nullable TipoResiduo tipo) {
        registrar.launch(RegistrarResiduoActivity.nuevo(this, tipo));
    }
}
