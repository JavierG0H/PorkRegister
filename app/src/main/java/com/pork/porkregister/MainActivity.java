package com.pork.porkregister;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper; // Administrador de SQLite
    private TextView tvTotal;
    private Button btnAgregarCarrera, btnRestarCarrera, btnCierreDia, btnVerHistorial, btnDiaActual;
    private double totalAcumulado = 0.0;
    private SharedPreferences sharedPreferences;
    private static final String PREFS_NAME = "PorkRegisterPrefs";
    private static final String KEY_TOTAL = "total_acumulado";
    private static final String KEY_HISTORIAL = "historial_dias";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvTotal = findViewById(R.id.tvTotal);
        btnAgregarCarrera = findViewById(R.id.btnAgregarCarrera);
        btnRestarCarrera = findViewById(R.id.btnRestarCarrera);
        btnCierreDia = findViewById(R.id.btnCierreDia);
        btnVerHistorial = findViewById(R.id.btnVerHistorial);
        btnDiaActual = findViewById(R.id.btnDiaActual);


        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        // Inicializamos el conector nativo de la Base de Datos
        dbHelper = new DatabaseHelper(this);

        totalAcumulado = sharedPreferences.getFloat(KEY_TOTAL, 0.0f);
        actualizarPantalla();

        // Acciones de los botones existentes
        btnAgregarCarrera.setOnClickListener(v -> mostrarDialogoModo(true));
        btnRestarCarrera.setOnClickListener(v -> mostrarDialogoModo(false));
        btnCierreDia.setOnClickListener(v -> confirmarCierreDia());
        btnVerHistorial.setOnClickListener(v -> mostrarHistorial());
        btnDiaActual.setOnClickListener(v -> mostrarDetalleDiaActual());

        // Código del botón de la burbuja
        findViewById(R.id.btnActivarBurbuja).setOnClickListener(v -> {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M && !android.provider.Settings.canDrawOverlays(this)) {
                try {
                    Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            android.net.Uri.parse("package:" + getPackageName()));
                    startActivityForResult(intent, 123);
                } catch (Exception e) {
                    try {
                        Intent intentGeneral = new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
                        startActivityForResult(intentGeneral, 123);
                    } catch (Exception ex) {
                        Intent intentInfo = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:" + getPackageName()));
                        startActivityForResult(intentInfo, 123);
                        Toast.makeText(this, "Busca 'Display over other apps' en opciones avanzadas", Toast.LENGTH_LONG).show();
                    }
                }
            } else {
                startService(new Intent(MainActivity.this, ServicioBurbuja.class));
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sharedPreferences != null) {
            totalAcumulado = sharedPreferences.getFloat("total_acumulado", 0.0f);
            actualizarPantalla();
        }
    }

    private void actualizarPantalla() {
        tvTotal.setText(String.format(Locale.getDefault(), "S/ %.2f", totalAcumulado));
    }

    private void guardarMontoActual() {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putFloat(KEY_TOTAL, (float) totalAcumulado);
        editor.apply();
        actualizarPantalla();
    }

    // ---------------- LÓGICA DE AGREGAR/RESTAR ----------------
    private void mostrarDialogoModo(boolean esSuma) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_agregar_carrera, null);
        builder.setView(dialogView);

        EditText etMonto = dialogView.findViewById(R.id.etMonto);
        Button btnCancelar = dialogView.findViewById(R.id.btnCancelar);
        Button btnGuardar = dialogView.findViewById(R.id.btnGuardar);

        if (!esSuma) {
            btnGuardar.setText("RESTAR");
            btnGuardar.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#EF4444")));
            btnGuardar.setTextColor(android.graphics.Color.WHITE);
        }

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        etMonto.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                btnGuardar.performClick();
                return true;
            }
            return false;
        });

        btnGuardar.setOnClickListener(v -> {
            String texto = etMonto.getText().toString().trim();
            if (!texto.isEmpty()) {
                try {
                    double monto = Double.parseDouble(texto);

                    // Capturamos el tiempo exacto en formato 24 horas (Ej: 19:42)
                    SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
                    String horaActual = sdf.format(new Date());

                    if (esSuma) {
                        totalAcumulado += monto;
                        // Guardamos carrera en SQLite de forma positiva
                        dbHelper.registrarCarrera((float) monto, horaActual);
                        android.media.MediaPlayer.create(this, R.raw.registro_pr).start();
                    } else {
                        totalAcumulado = Math.max(0.0, totalAcumulado - monto);
                        // Guardamos la resta en SQLite de forma negativa para el control
                        dbHelper.registrarCarrera((float) -monto, horaActual);
                    }

                    guardarMontoActual();
                    dialog.dismiss();
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Monto inválido", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnCancelar.setOnClickListener(v -> dialog.dismiss());
        dialog.show();

        etMonto.requestFocus();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
    }

    // ---------------- LÓGICA DE GSON (HISTORIAL) ----------------
    private ArrayList<RegistroDia> obtenerHistorialDesdeMemoria() {
        String json = sharedPreferences.getString(KEY_HISTORIAL, null);
        if (json == null) return new ArrayList<>();
        Gson gson = new Gson();
        Type type = new TypeToken<ArrayList<RegistroDia>>() {}.getType();
        return gson.fromJson(json, type);
    }

    private void guardarHistorialEnMemoria(ArrayList<RegistroDia> lista) {
        Gson gson = new Gson();
        String json = gson.toJson(lista);
        sharedPreferences.edit().putString(KEY_HISTORIAL, json).apply();
    }

    // ---------------- CUADRO DE DIÁLOGO MODERNO GENÉRICO ----------------
    private void mostrarDialogoConfirmacion(String titulo, String mensaje, String textoBotonRojo, Runnable accionConfirmada) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_confirmacion, null);
        builder.setView(view);

        TextView tvTitulo = view.findViewById(R.id.tvTituloConfirmacion);
        TextView tvMensaje = view.findViewById(R.id.tvMensajeConfirmacion);
        Button btnCancelar = view.findViewById(R.id.btnCancelarConfirmacion);
        Button btnConfirmar = view.findViewById(R.id.btnAccionConfirmacion);

        tvTitulo.setText(titulo);
        tvMensaje.setText(mensaje);
        btnConfirmar.setText(textoBotonRojo);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        btnCancelar.setOnClickListener(v -> dialog.dismiss());
        btnConfirmar.setOnClickListener(v -> {
            accionConfirmada.run();
            dialog.dismiss();
        });

        dialog.show();
    }

    private void confirmarCierreDia() {
        mostrarDialogoConfirmacion(
                "¿Cerrar turno?",
                "El marcador regresará a S/ 0.00, se archivará el total y se vaciará el desglose del día actual.",
                "CERRAR DÍA",
                () -> {
                    Calendar calendar = Calendar.getInstance();
                    SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy - hh:mm a", Locale.getDefault());
                    String fechaActual = dateFormat.format(calendar.getTime());

                    ArrayList<RegistroDia> historial = obtenerHistorialDesdeMemoria();
                    historial.add(new RegistroDia(fechaActual, totalAcumulado));
                    guardarHistorialEnMemoria(historial);

                    // AL CERRAR TURNO: Limpiamos la tabla del día actual en SQLite por completo
                    dbHelper.limpiarHistorialDiario();

                    totalAcumulado = 0.0;
                    guardarMontoActual();
                    Toast.makeText(MainActivity.this, "Turno cerrado correctamente", Toast.LENGTH_SHORT).show();
                }
        );
    }

    // ---------------- VENTANA MODERNA DE HISTORIAL CON OPCIÓN DE BORRAR ----------------
    private void mostrarHistorial() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_historial, null);
        builder.setView(dialogView);

        LinearLayout llContenedor = dialogView.findViewById(R.id.llContenedorHistorial);
        Button btnCerrar = dialogView.findViewById(R.id.btnCerrarHistorial);

        AlertDialog dialogHistorial = builder.create();
        if (dialogHistorial.getWindow() != null) dialogHistorial.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        ArrayList<RegistroDia> historial = obtenerHistorialDesdeMemoria();

        if (historial.isEmpty()) {
            TextView tvVacio = new TextView(this);
            tvVacio.setText("No hay turnos cerrados todavía.");
            tvVacio.setTextColor(android.graphics.Color.parseColor("#94A3B8"));
            llContenedor.addView(tvVacio);
        } else {
            for (int i = historial.size() - 1; i >= 0; i--) {
                final int indexAfectado = i;
                RegistroDia registro = historial.get(i);

                View filaView = getLayoutInflater().inflate(R.layout.item_historial, null);
                TextView tvFecha = filaView.findViewById(R.id.tvFechaItem);
                TextView tvMonto = filaView.findViewById(R.id.tvMontoItem);
                Button btnBorrar = filaView.findViewById(R.id.btnEliminarItem);

                tvFecha.setText(registro.getFecha());
                tvMonto.setText(String.format(Locale.getDefault(), "S/ %.2f", registro.getMontoTotal()));

                btnBorrar.setOnClickListener(v -> {
                    mostrarDialogoConfirmacion(
                            "¿Borrar este registro?",
                            "Esta acción no se puede deshacer.",
                            "BORRAR",
                            () -> {
                                historial.remove(indexAfectado);
                                guardarHistorialEnMemoria(historial);
                                dialogHistorial.dismiss();
                                mostrarHistorial();
                            }
                    );
                });

                llContenedor.addView(filaView);
            }
        }

        btnCerrar.setOnClickListener(v -> dialogHistorial.dismiss());
        dialogHistorial.show();
    }
    // ---------------- VENTANA DEL DESGLOSE DEL DÍA ACTUAL (SQLITE) ----------------
    private void mostrarDetalleDiaActual() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        // Reutilizamos el layout inflable del historial para mantener la estética limpia
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_historial, null);
        builder.setView(dialogView);

        LinearLayout llContenedor = dialogView.findViewById(R.id.llContenedorHistorial);
        Button btnCerrar = dialogView.findViewById(R.id.btnCerrarHistorial);

        // Cambiamos el título del diálogo dinámicamente para que sepa dónde está parado
        // Simplemente busca el contenedor y limpia la advertencia
        // LÍNEA CON ERROR:
        TextView tvTitulo = dialogView.findViewById(R.id.tvTituloConfirmacion);
        if (tvTitulo != null) {
            tvTitulo.setText("Control del Día Actual");
        }
        // Nota: Si tienes un TextView de título en tu dialog_historial, puedes asignarle "Control del Día Actual"

        AlertDialog dialogDia = builder.create();
        if (dialogDia.getWindow() != null) dialogDia.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        // Consultamos los datos en caliente desde SQLite
        android.database.Cursor cursor = dbHelper.obtenerHistorial();

        if (cursor == null || cursor.getCount() == 0) {
            TextView tvVacio = new TextView(this);
            tvVacio.setText("No hay servicios registrados en este turno.");
            tvVacio.setTextColor(android.graphics.Color.parseColor("#94A3B8"));
            tvVacio.setGravity(android.view.Gravity.CENTER);
            llContenedor.addView(tvVacio);
        } else {
            // Recorremos las filas devuelvas por SQLite
            while (cursor.moveToNext()) {
                final int idRegistro = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
                final float monto = cursor.getFloat(cursor.getColumnIndexOrThrow("monto"));
                String hora = cursor.getString(cursor.getColumnIndexOrThrow("hora"));

                // Inflamos el diseño de la fila individual
                View filaView = getLayoutInflater().inflate(R.layout.item_historial, null);
                TextView tvFechaHora = filaView.findViewById(R.id.tvFechaItem);
                TextView tvMontoItem = filaView.findViewById(R.id.tvMontoItem);
                Button btnBorrar = filaView.findViewById(R.id.btnEliminarItem);

                // Mostramos la hora y el monto con su formato de moneda
                tvFechaHora.setText("Hora: " + hora);
                tvMontoItem.setText(String.format(Locale.getDefault(), "S/ %.2f", monto));

                // Si es un monto negativo (resta), lo pintamos sutilmente de rojo para diferenciarlo
                if (monto < 0) {
                    tvMontoItem.setTextColor(android.graphics.Color.parseColor("#EF4444"));
                }

                // El "botón de arrepentimiento" por si lo anotó doble
                btnBorrar.setOnClickListener(v -> {
                    mostrarDialogoConfirmacion(
                            "¿Eliminar este servicio?",
                            String.format(Locale.getDefault(), "Se removerá el registro de S/ %.2f de la lista.", monto),
                            "ELIMINAR",
                            () -> {
                                // 1. Lo borramos físicamente de SQLite
                                dbHelper.eliminarRegistro(idRegistro);

                                // 2. REVERSA MATEMÁTICA: Restamos (o sumamos si era negativo) del total acumulado
                                totalAcumulado -= monto;
                                if (totalAcumulado < 0) totalAcumulado = 0.0;
                                guardarMontoActual(); // Guarda en SharedPreferences y actualiza pantalla principal

                                dialogDia.dismiss();
                                mostrarDetalleDiaActual(); // Recarga la lista para ver el cambio instantáneo
                            }
                    );
                });

                llContenedor.addView(filaView);
            }
        }

        if (cursor != null) cursor.close();

        btnCerrar.setOnClickListener(v -> dialogDia.dismiss());
        dialogDia.show();
    }
}