package com.edward00501.ecoresiduos;

import android.os.Bundle;
import android.security.NetworkSecurityPolicy;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.edward00501.ecoresiduos.api.Sincronizador;
import com.edward00501.ecoresiduos.api.SincronizarWorker;
import com.edward00501.ecoresiduos.database.DatabaseHelper;
import com.edward00501.ecoresiduos.databinding.ActivitySincronizarBinding;
import com.edward00501.ecoresiduos.vistas.AlEscribir;

import java.util.UUID;

import okhttp3.HttpUrl;

/** A qué servidor se envían los registros y cuántos faltan. */
public class SincronizarActivity extends PantallaActivity {
    private ActivitySincronizarBinding vista;
    private boolean enviando;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        vista = ActivitySincronizarBinding.inflate(getLayoutInflater());
        mostrar(vista.getRoot());
        conVolver(vista.barra);

        if (estado == null) vista.direccion.setText(Sesion.servidor(this));
        vista.direccion.addTextChangedListener(new AlEscribir(() -> vista.campoDireccion.setError(null)));
        vista.guardar.setOnClickListener(v -> guardarDireccion());
        vista.enviar.setOnClickListener(v -> enviar());
        // Si se envía solo mientras se mira esta pantalla, la cuenta también cambia.
        WorkManager.getInstance(this).getWorkInfosForUniqueWorkLiveData(SincronizarWorker.TRABAJO)
                .observe(this, trabajos -> mostrarCuenta());
    }

    @Override
    protected void onResume() {
        super.onResume();
        mostrarCuenta();
    }

    private void mostrarCuenta() {
        boolean hayServidor = !Sesion.servidor(this).isEmpty();
        int faltan = DatabaseHelper.de(this).cuantosFaltanEnviar();
        vista.explicacion.setText(hayServidor ? R.string.envio_explicacion : R.string.envio_sin_servidor);
        vista.cuenta.setVisibility(hayServidor ? View.VISIBLE : View.GONE);
        vista.cuenta.setText(faltan == 0 ? getString(R.string.envio_faltan_cero)
                : getResources().getQuantityString(R.plurals.por_enviar, faltan, faltan));
        vista.enviar.setVisibility(hayServidor ? View.VISIBLE : View.GONE);
        vista.enviar.setEnabled(faltan > 0 && !enviando);
        vista.enviar.setText(enviando ? R.string.envio_enviando : R.string.envio_ahora);
    }

    private void guardarDireccion() {
        String escrita = String.valueOf(vista.direccion.getText()).trim();
        String direccion = "";
        if (!escrita.isEmpty()) {
            HttpUrl url = HttpUrl.parse(escrita.endsWith("/") ? escrita : escrita + "/");
            if (url == null || url.querySize() > 0) {
                vista.campoDireccion.setError(getString(R.string.envio_direccion_error));
                return;
            }
            if (!url.isHttps() && !NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted(url.host())) {
                vista.campoDireccion.setError(getString(R.string.envio_direccion_insegura));
                return;
            }
            direccion = url.toString();
        }

        if (!direccion.equals(Sesion.servidor(this))) {
            // Ese servidor todavía no tiene nada de este celular.
            DatabaseHelper.de(this).marcarTodoPorEnviar();
            Sesion.ponerServidor(this, direccion);
            SincronizarWorker.programar(this);
        }
        vista.direccion.setText(direccion);
        vista.direccion.setSelection(direccion.length());
        vista.resultado.setVisibility(View.GONE);
        mostrarCuenta();
        avisar(vista.getRoot(), getString(direccion.isEmpty() ? R.string.envio_quitado : R.string.envio_guardado));
    }

    private void enviar() {
        enviando = true;
        vista.resultado.setVisibility(View.GONE);
        mostrarCuenta();
        UUID pedido = SincronizarWorker.ahora(this).getId();
        WorkManager.getInstance(this).getWorkInfoByIdLiveData(pedido).observe(this, trabajo -> {
            if (trabajo != null && trabajo.getState().isFinished()) terminar(trabajo);
        });
    }

    private void terminar(WorkInfo trabajo) {
        enviando = false;
        mostrarCuenta();
        mostrarResultado(trabajo.getOutputData().getString(SincronizarWorker.ESTADO));
    }

    private void mostrarResultado(@Nullable String estado) {
        if (estado == null) return;
        Sincronizador.Estado resultado = Sincronizador.Estado.valueOf(estado);
        vista.resultado.setVisibility(View.VISIBLE);
        vista.resultado.setTextColor(getColor(
                resultado == Sincronizador.Estado.COMPLETO ? R.color.verde : R.color.peligro));
        vista.resultado.setText(switch (resultado) {
            case COMPLETO -> R.string.envio_completo;
            case SIN_SERVIDOR -> R.string.envio_sin_servidor;
            case SIN_CONEXION -> R.string.envio_sin_conexion;
            case FALLO_SERVIDOR -> R.string.envio_fallo;
            case RECHAZADO -> R.string.envio_rechazado;
        });
    }
}
