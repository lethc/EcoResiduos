package com.edward00501.ecoresiduos.api;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.edward00501.ecoresiduos.Sesion;

import java.util.concurrent.TimeUnit;

/** Sincroniza sin que nadie lo pida: espera a que haya internet y reintenta si algo falla. */
public class SincronizarWorker extends Worker {
    public static final String TRABAJO = "sincronizar";
    public static final String ESTADO = "estado";
    public static final String ENVIADOS = "enviados";
    private static final String MANUAL = "manual";

    public SincronizarWorker(@NonNull Context contexto, @NonNull WorkerParameters parametros) {
        super(contexto, parametros);
    }

    /** Después de cada cambio. Android lo hace en cuanto haya conexión, aunque la app esté cerrada. */
    public static void programar(Context contexto) {
        if (Sesion.servidor(contexto).isEmpty()) return;
        OneTimeWorkRequest pedido = new OneTimeWorkRequest.Builder(SincronizarWorker.class)
                .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build();
        WorkManager.getInstance(contexto)
                .enqueueUniqueWork(TRABAJO, ExistingWorkPolicy.APPEND_OR_REPLACE, pedido);
    }

    /** Cuando alguien toca «Enviar ahora»: responde enseguida, aunque no haya conexión. */
    public static OneTimeWorkRequest ahora(Context contexto) {
        OneTimeWorkRequest pedido = new OneTimeWorkRequest.Builder(SincronizarWorker.class)
                .setInputData(new Data.Builder().putBoolean(MANUAL, true).build())
                .build();
        WorkManager.getInstance(contexto).enqueueUniqueWork(TRABAJO, ExistingWorkPolicy.REPLACE, pedido);
        return pedido;
    }

    @NonNull
    @Override
    public Result doWork() {
        Sincronizador.Resultado resultado = Sincronizador.sincronizar(getApplicationContext());
        boolean reintentable = resultado.estado() == Sincronizador.Estado.SIN_CONEXION
                || resultado.estado() == Sincronizador.Estado.FALLO_SERVIDOR;
        if (reintentable) {
            if (!getInputData().getBoolean(MANUAL, false)) return Result.retry();
            // El pedido manual reemplazó al automático, así que se deja otro esperando.
            programar(getApplicationContext());
        }
        return Result.success(new Data.Builder()
                .putString(ESTADO, resultado.estado().name())
                .putInt(ENVIADOS, resultado.enviados())
                .build());
    }
}
