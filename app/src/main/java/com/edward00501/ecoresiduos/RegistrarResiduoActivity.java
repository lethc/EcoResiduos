package com.edward00501.ecoresiduos;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.edward00501.ecoresiduos.api.SincronizarWorker;
import com.edward00501.ecoresiduos.database.DatabaseHelper;
import com.edward00501.ecoresiduos.databinding.ActivityRegistrarResiduoBinding;
import com.edward00501.ecoresiduos.modelo.Cantidades;
import com.edward00501.ecoresiduos.modelo.Fechas;
import com.edward00501.ecoresiduos.modelo.Residuo;
import com.edward00501.ecoresiduos.modelo.TipoResiduo;
import com.edward00501.ecoresiduos.modelo.Unidad;
import com.edward00501.ecoresiduos.vistas.AlEscribir;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

/** Formulario para registrar un residuo nuevo o editar uno que ya existe. */
public class RegistrarResiduoActivity extends PantallaActivity {
    private static final String TIPO = "tipo";
    private static final String ID = "id";
    private static final String UNIDAD = "unidad";
    private static final String FECHA = "fecha";
    private static final String RECIPIENTES = "recipientes";

    private ActivityRegistrarResiduoBinding vista;
    private DatabaseHelper base;
    /** El registro que se edita, o null si es uno nuevo. */
    @Nullable private Residuo original;
    @Nullable private TipoResiduo tipo;
    private Unidad unidad = Unidad.KG;
    private LocalDate fecha = LocalDate.now();
    private int recipientes = 1;
    private String ubicacionInicial = "";

    public static Intent nuevo(Context contexto, @Nullable TipoResiduo tipo) {
        return new Intent(contexto, RegistrarResiduoActivity.class)
                .putExtra(TIPO, tipo == null ? null : tipo.clave);
    }

    public static Intent editar(Context contexto, long id) {
        return new Intent(contexto, RegistrarResiduoActivity.class).putExtra(ID, id);
    }

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        vista = ActivityRegistrarResiduoBinding.inflate(getLayoutInflater());
        mostrar(vista.getRoot());
        conVolver(vista.barra);
        base = DatabaseHelper.de(this);

        long id = getIntent().getLongExtra(ID, 0);
        if (id != 0) {
            original = base.buscar(id);
            if (original == null) {
                finish();
                return;
            }
        }
        setTitle(original == null ? R.string.registrar_titulo : R.string.editar_titulo);
        vista.barra.setTitle(getTitle());
        vista.guardar.setText(original == null ? R.string.registrar_guardar : R.string.editar_guardar);

        cargarTiposResiduo();
        cargarUnidades();
        cargarUbicaciones();
        if (estado != null) recuperar(estado);
        else if (original != null) llenar(original);
        else empezarNuevo();
        mostrarTipo();
        mostrarRecipientes();
        vista.fecha.setText(Fechas.cercana(this, fecha));

        vista.fecha.setOnClickListener(v -> mostrarCalendario());
        vista.menos.setOnClickListener(v -> cambiarRecipientes(-1));
        vista.mas.setOnClickListener(v -> cambiarRecipientes(1));
        vista.guardar.setOnClickListener(v -> guardar());
        vista.cantidad.addTextChangedListener(new AlEscribir(() -> {
            vista.campoCantidad.setError(null);
            mostrarTotal();
        }));
        vista.ubicacion.addTextChangedListener(new AlEscribir(() -> vista.campoUbicacion.setError(null)));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                salir();
            }
        });
    }

    // Preparación

    private void cargarTiposResiduo() {
        vista.tachos.comoOpciones();
        vista.tachos.alTocar(elegido -> {
            tipo = elegido;
            vista.errorTipo.setVisibility(View.GONE);
            mostrarTipo();
        });
    }

    private void cargarUnidades() {
        vista.unidad.setAdapter(new ArrayAdapter<>(this, R.layout.item_opcion, Unidad.values()));
        vista.unidad.setOnItemClickListener((lista, v, posicion, id) -> {
            unidad = Unidad.values()[posicion];
            mostrarTotal();
        });
        vista.unidad.setText(unidad.simbolo, false);
    }

    private void cargarUbicaciones() {
        vista.ubicacion.setAdapter(new ArrayAdapter<>(this, R.layout.item_opcion, base.ubicaciones()));
    }

    private void empezarNuevo() {
        String clave = getIntent().getStringExtra(TIPO);
        if (clave != null) tipo = TipoResiduo.deClave(clave);
        // Lo habitual es registrar varios residuos del mismo lugar.
        List<String> usadas = base.ubicaciones();
        if (!usadas.isEmpty()) ubicacionInicial = usadas.get(0);
        vista.ubicacion.setText(ubicacionInicial, false);
    }

    private void llenar(Residuo r) {
        tipo = r.tipo();
        unidad = r.unidad();
        fecha = r.fecha();
        vista.cantidad.setText(Cantidades.paraEditar(r.cantidad()));
        vista.unidad.setText(unidad.simbolo, false);
        vista.ubicacion.setText(r.ubicacion(), false);
        vista.observaciones.setText(r.observaciones());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putString(TIPO, tipo == null ? null : tipo.clave);
        estado.putString(UNIDAD, unidad.simbolo);
        estado.putString(FECHA, fecha.toString());
        estado.putInt(RECIPIENTES, recipientes);
        estado.putString("ubicacionInicial", ubicacionInicial);
    }

    private void recuperar(Bundle estado) {
        String clave = estado.getString(TIPO);
        tipo = clave == null ? null : TipoResiduo.deClave(clave);
        unidad = Unidad.deSimbolo(estado.getString(UNIDAD, unidad.simbolo));
        fecha = LocalDate.parse(estado.getString(FECHA, fecha.toString()));
        recipientes = estado.getInt(RECIPIENTES, 1);
        ubicacionInicial = estado.getString("ubicacionInicial", "");
        vista.unidad.setText(unidad.simbolo, false);
    }

    // Lo que cambia mientras se llena

    private void mostrarTipo() {
        vista.tachos.elegir(tipo);
        vista.ayudaTipo.setVisibility(tipo == null ? View.GONE : View.VISIBLE);
        vista.seguridad.setVisibility(tipo == TipoResiduo.PELIGROSO ? View.VISIBLE : View.GONE);
        if (tipo != null) {
            vista.ayudaTipo.setText(getString(R.string.registrar_tipo_ayuda,
                    getString(tipo.nombreColor), getString(tipo.ejemplo)));
        }
    }

    private void cambiarRecipientes(int cambio) {
        recipientes = Math.max(1, Math.min(Cantidades.MAXIMO_RECIPIENTES, recipientes + cambio));
        mostrarRecipientes();
    }

    private void mostrarRecipientes() {
        vista.recipientes.setText(String.valueOf(recipientes));
        vista.menos.setEnabled(recipientes > 1);
        vista.mas.setEnabled(recipientes < Cantidades.MAXIMO_RECIPIENTES);
        vista.campoCantidad.setHint(getString(
                recipientes == 1 ? R.string.registrar_cantidad : R.string.registrar_cantidad_cada));
        mostrarTotal();
    }

    private void mostrarTotal() {
        double cada = Cantidades.leer(vista.cantidad.getText());
        vista.total.setText(getString(R.string.registrar_total,
                Double.isNaN(cada) ? "0 " + unidad.simbolo : Cantidades.con(Cantidades.total(cada, recipientes), unidad)));
    }

    /** No deja elegir fechas futuras: solo se registra lo que ya se recolectó. */
    private void mostrarCalendario() {
        DatePickerDialog calendario = new DatePickerDialog(this, (v, anio, mes, dia) -> {
            fecha = LocalDate.of(anio, mes + 1, dia);
            vista.fecha.setText(Fechas.cercana(this, fecha));
        }, fecha.getYear(), fecha.getMonthValue() - 1, fecha.getDayOfMonth());
        calendario.getDatePicker().setMaxDate(LocalDate.now().atTime(23, 59)
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
        calendario.show();
    }

    // Guardar y salir

    private void guardar() {
        double cada = Cantidades.leer(vista.cantidad.getText());
        double total = Double.isNaN(cada) ? 0 : Cantidades.total(cada, recipientes);
        String ubicacion = texto(vista.ubicacion.getText());

        View primero = null;
        if (ubicacion.isEmpty()) {
            vista.campoUbicacion.setError(getString(R.string.registrar_ubicacion_error));
            primero = vista.ubicacion;
        }
        if (total <= 0 || total > Cantidades.MAXIMO) {
            vista.campoCantidad.setError(getString(total > Cantidades.MAXIMO || esMuyGrande()
                    ? R.string.registrar_cantidad_mucha : R.string.registrar_cantidad_error));
            primero = vista.cantidad;
        }
        if (tipo == null) {
            vista.errorTipo.setVisibility(View.VISIBLE);
            primero = vista.errorTipo;
        }
        if (primero != null) {
            irA(primero);
            return;
        }

        String observaciones = texto(vista.observaciones.getText());
        if (original == null) {
            base.agregar(tipo, total, unidad, fecha, ubicacion, observaciones, Sesion.trabajador(this));
        } else {
            base.actualizar(original.id(), tipo, total, unidad, fecha, ubicacion, observaciones);
        }
        SincronizarWorker.programar(this);
        setResult(RESULT_OK);
        finish();
    }

    private boolean esMuyGrande() {
        return texto(vista.cantidad.getText()).matches("[1-9]\\d{5,}([.,]\\d*)?");
    }

    private void irA(View campo) {
        if (campo == vista.errorTipo) {
            vista.contenido.smoothScrollTo(0, 0);
            vista.errorTipo.announceForAccessibility(vista.errorTipo.getText());
        } else {
            campo.requestFocus();
            getSystemService(InputMethodManager.class).showSoftInput(campo, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private boolean hayCambios() {
        String cantidad = texto(vista.cantidad.getText());
        String ubicacion = texto(vista.ubicacion.getText());
        String observaciones = texto(vista.observaciones.getText());
        if (original == null) {
            return !cantidad.isEmpty() || !observaciones.isEmpty() || !ubicacion.equals(ubicacionInicial);
        }
        return tipo != original.tipo() || unidad != original.unidad() || !fecha.equals(original.fecha())
                || recipientes != 1
                || !Objects.equals(cantidad, Cantidades.paraEditar(original.cantidad()))
                || !ubicacion.equals(original.ubicacion()) || !observaciones.equals(original.observaciones());
    }

    private void salir() {
        if (!hayCambios()) {
            finish();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.descartar_titulo)
                .setMessage(R.string.descartar_texto)
                .setPositiveButton(R.string.descartar_salir, (d, b) -> finish())
                .setNegativeButton(R.string.descartar_seguir, null)
                .show();
    }

    private static String texto(@Nullable Editable editable) {
        return editable == null ? "" : editable.toString().trim();
    }
}
