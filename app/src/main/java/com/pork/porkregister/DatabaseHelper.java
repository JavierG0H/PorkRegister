package com.pork.porkregister;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    // Nombre de tu archivo de base de datos interno
    private static final String DATABASE_NAME = "PorkRegisterDB.db";
    private static final int DATABASE_VERSION = 1;
    private static final String TABLE_NAME = "historial_diario";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Este método se ejecuta la PRIMERA vez que se instala la app. Crea la tabla.
    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_NAME + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "monto REAL, " +
                "hora TEXT)";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME);
        onCreate(db);
    }

    // 1. Guardar una nueva carrera (Monto y Hora)
    public void registrarCarrera(float monto, String hora) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put("monto", monto);
        contentValues.put("hora", hora);
        db.insert(TABLE_NAME, null, contentValues);
        db.close();
    }

    // 2. Leer todo el historial (Ordenado del más nuevo al más viejo)
    public Cursor obtenerHistorial() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_NAME + " ORDER BY id DESC", null);
    }

    // 3. Borrar UN SOLO registro (Por si tu papá se equivoca)
    public void eliminarRegistro(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_NAME, "id=?", new String[]{String.valueOf(id)});
        db.close();
    }

    // 4. Limpiar todo al Cerrar el Día
    public void limpiarHistorialDiario() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.execSQL("DELETE FROM " + TABLE_NAME);
        db.close();
    }
}