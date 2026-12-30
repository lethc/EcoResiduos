package com.edward00501.ecoresiduos.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.edward00501.ecoresiduos.modelo.Filtro;
import com.edward00501.ecoresiduos.modelo.Residuo;
import com.edward00501.ecoresiduos.modelo.TipoResiduo;
import com.edward00501.ecoresiduos.modelo.Unidad;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * La base de datos del celular. Todo se guarda aquí primero, haya internet o no; lo que falta
 * enviar queda marcado para el {@code Sincronizador}.
 */
public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String ARCHIVO = "ecoresiduos.db";
    private static final int VERSION = 1;

    private static final int PENDIENTE = 0;
    private static final int ENVIADO = 1;
    /** Se borró en el celular, pero el servidor aún no lo sabe. */
    private static final int BORRADO = 2;

    private static final String CONSULTA = "SELECT r.id, r.codigo, r.tipo, r.cantidad, r.unidad, r.fecha, "
            + "r.ubicacion, r.observaciones, t.nombre, r.version, r.estado "
            + "FROM residuo r JOIN trabajador t ON t.id = r.trabajador_id ";

    private static DatabaseHelper instancia;

    public static synchronized DatabaseHelper de(Context contexto) {
        if (instancia == null) instancia = new DatabaseHelper(contexto.getApplicationContext());
        return instancia;
    }

    private DatabaseHelper(Context contexto) {
        super(contexto, ARCHIVO, null, VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE trabajador ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "nombre TEXT NOT NULL UNIQUE COLLATE NOCASE)");
        db.execSQL("CREATE TABLE residuo ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "codigo TEXT NOT NULL UNIQUE, "
                + "tipo TEXT NOT NULL, "
                + "cantidad REAL NOT NULL CHECK (cantidad > 0), "
                + "unidad TEXT NOT NULL, "
                + "fecha TEXT NOT NULL, "
                + "ubicacion TEXT NOT NULL, "
                + "observaciones TEXT NOT NULL DEFAULT '', "
                + "trabajador_id INTEGER NOT NULL REFERENCES trabajador(id), "
                + "version INTEGER NOT NULL DEFAULT 1, "
                + "estado INTEGER NOT NULL DEFAULT " + PENDIENTE + ")");
        db.execSQL("CREATE INDEX residuo_por_fecha ON residuo(fecha)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int antes, int despues) {
        // Es la primera versión: todavía no hay nada que actualizar.
    }

    // Trabajadores

    public List<String> trabajadores() {
        return textos("SELECT nombre FROM trabajador ORDER BY nombre COLLATE NOCASE");
    }

    /** Devuelve el nombre como ya estaba guardado, si solo cambian las mayúsculas. */
    public String registrarTrabajador(String nombre) {
        idTrabajador(getWritableDatabase(), nombre);
        return textos("SELECT nombre FROM trabajador WHERE nombre = ?", nombre).get(0);
    }

    private long idTrabajador(SQLiteDatabase db, String nombre) {
        ContentValues datos = new ContentValues();
        datos.put("nombre", nombre);
        db.insertWithOnConflict("trabajador", null, datos, SQLiteDatabase.CONFLICT_IGNORE);
        try (Cursor c = db.rawQuery("SELECT id FROM trabajador WHERE nombre = ?", new String[]{nombre})) {
            c.moveToFirst();
            return c.getLong(0);
        }
    }

    // Residuos

    public long agregar(TipoResiduo tipo, double cantidad, Unidad unidad, LocalDate fecha,
                        String ubicacion, String observaciones, String trabajador) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues datos = datos(tipo, cantidad, unidad, fecha, ubicacion, observaciones);
        datos.put("codigo", UUID.randomUUID().toString());
        datos.put("trabajador_id", idTrabajador(db, trabajador));
        return db.insertOrThrow("residuo", null, datos);
    }

    /** Cambia los datos y deja el registro por enviar otra vez. Quién lo registró no cambia. */
    public void actualizar(long id, TipoResiduo tipo, double cantidad, Unidad unidad, LocalDate fecha,
                           String ubicacion, String observaciones) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.update("residuo", datos(tipo, cantidad, unidad, fecha, ubicacion, observaciones),
                    "id = ?", args(id));
            db.execSQL("UPDATE residuo SET version = version + 1, estado = ? WHERE id = ? AND estado <> ?",
                    new Object[]{PENDIENTE, id, BORRADO});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Lo quita de las listas al instante; desaparece del todo cuando el servidor también lo borra. */
    public void eliminar(long id) {
        getWritableDatabase().execSQL("UPDATE residuo SET version = version + 1, estado = ? WHERE id = ?",
                new Object[]{BORRADO, id});
    }

    private static ContentValues datos(TipoResiduo tipo, double cantidad, Unidad unidad, LocalDate fecha,
                                       String ubicacion, String observaciones) {
        ContentValues datos = new ContentValues();
        datos.put("tipo", tipo.clave);
        datos.put("cantidad", cantidad);
        datos.put("unidad", unidad.simbolo);
        datos.put("fecha", fecha.toString());
        datos.put("ubicacion", ubicacion);
        datos.put("observaciones", observaciones);
        return datos;
    }

    @Nullable
    public Residuo buscar(long id) {
        List<Residuo> encontrados = residuos("WHERE r.id = ? AND r.estado <> " + BORRADO, String.valueOf(id));
        return encontrados.isEmpty() ? null : encontrados.get(0);
    }

    /** Todos, del más reciente al más antiguo. */
    public List<Residuo> listar() {
        return residuos("WHERE r.estado <> " + BORRADO + " ORDER BY r.fecha DESC, r.id DESC");
    }

    public List<Residuo> listar(Filtro filtro) {
        List<Residuo> aceptados = new ArrayList<>();
        for (Residuo r : residuos("WHERE r.estado <> " + BORRADO + " AND r.fecha BETWEEN ? AND ? "
                + "ORDER BY r.fecha DESC, r.id DESC", filtro.desde().toString(), filtro.hasta().toString())) {
            if (filtro.acepta(r)) aceptados.add(r);
        }
        return aceptados;
    }

    /** Los lugares ya usados, primero el último. */
    public List<String> ubicaciones() {
        return textos("SELECT ubicacion FROM residuo WHERE estado <> " + BORRADO
                + " GROUP BY ubicacion COLLATE NOCASE ORDER BY MAX(id) DESC");
    }

    // Sincronización

    public int cuantosFaltanEnviar() {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM residuo WHERE estado <> " + ENVIADO, null)) {
            c.moveToFirst();
            return c.getInt(0);
        }
    }

    public List<Residuo> porEnviar() {
        return residuos("WHERE r.estado = " + PENDIENTE + " ORDER BY r.id");
    }

    public List<Residuo> porBorrarEnServidor() {
        return residuos("WHERE r.estado = " + BORRADO + " ORDER BY r.id");
    }

    /** Solo si no cambió mientras se enviaba. */
    public void marcarEnviado(Residuo r) {
        getWritableDatabase().execSQL("UPDATE residuo SET estado = ? WHERE id = ? AND version = ?",
                new Object[]{ENVIADO, r.id(), r.version()});
    }

    public void olvidar(Residuo r) {
        getWritableDatabase().delete("residuo", "id = ? AND estado = " + BORRADO, args(r.id()));
    }

    /** Al cambiar de servidor hay que volver a enviarlo todo. */
    public void marcarTodoPorEnviar() {
        getWritableDatabase().execSQL("UPDATE residuo SET estado = ? WHERE estado = ?",
                new Object[]{PENDIENTE, ENVIADO});
    }

    // Lectura

    private List<Residuo> residuos(String condicion, String... valores) {
        List<Residuo> lista = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(CONSULTA + condicion, valores)) {
            while (c.moveToNext()) {
                lista.add(new Residuo(c.getLong(0), c.getString(1), TipoResiduo.deClave(c.getString(2)),
                        c.getDouble(3), Unidad.deSimbolo(c.getString(4)), LocalDate.parse(c.getString(5)),
                        c.getString(6), c.getString(7), c.getString(8), c.getInt(9), c.getInt(10) == ENVIADO));
            }
        }
        return lista;
    }

    private List<String> textos(String consulta, String... valores) {
        List<String> lista = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(consulta, valores)) {
            while (c.moveToNext()) lista.add(c.getString(0));
        }
        return lista;
    }

    private static String[] args(long id) {
        return new String[]{String.valueOf(id)};
    }

    /** Cada prueba empieza con una base nueva. */
    @VisibleForTesting
    public static synchronized void cerrar() {
        if (instancia != null) instancia.close();
        instancia = null;
    }
}
