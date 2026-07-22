package com.pork.porkregister;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.app.Activity;
import java.util.Locale;
import java.text.SimpleDateFormat;
import java.util.Date;

public class DialogoRapidoActivity extends Activity {

    private SharedPreferences sharedPreferences;
    private float totalAcumulado = 0.0f;
    private DatabaseHelper dbHelper; // 1. Declaramos el helper de la BD

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dialogo_rapido);

        getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        // Inicializamos SharedPreferences y nuestra Base de Datos
        sharedPreferences = getSharedPreferences("PorkRegisterPrefs", Context.MODE_PRIVATE);
        if (sharedPreferences != null) {
            totalAcumulado = sharedPreferences.getFloat("total_acumulado", 0.0f);
        }

        dbHelper = new DatabaseHelper(this); // 2. Inicializamos el helper

        EditText etMontoRapido = findViewById(R.id.etMontoRapido);
        Button btnCancelar = findViewById(R.id.btnCancelarRapido);
        Button btnGuardar = findViewById(R.id.btnGuardarRapido);

        if (etMontoRapido != null) {
            etMontoRapido.requestFocus();
            getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);

            etMontoRapido.setOnKeyListener((v, keyCode, event) -> {
                if (event.getAction() == android.view.KeyEvent.ACTION_DOWN && keyCode == android.view.KeyEvent.KEYCODE_ENTER) {
                    if (btnGuardar != null) btnGuardar.performClick();
                    return true;
                }
                return false;
            });
        }

        if (btnGuardar != null && etMontoRapido != null) {
            btnGuardar.setOnClickListener(v -> {
                String texto = etMontoRapido.getText().toString().trim();
                if (!texto.isEmpty()) {
                    try {
                        float monto = Float.parseFloat(texto);
                        totalAcumulado += monto;

                        // Guardar el total general
                        SharedPreferences.Editor editor = sharedPreferences.edit();
                        editor.putFloat("total_acumulado", totalAcumulado);
                        editor.apply();

                        // 3. CAPTURAR HORA Y GUARDAR EN SQLITE
                        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
                        String horaActual = sdf.format(new Date());
                        dbHelper.registrarCarrera(monto, horaActual);
                        android.media.MediaPlayer.create(this, R.raw.registro_pr).start();

                        Toast.makeText(this, String.format(Locale.getDefault(), "Agregado: S/ %.2f", monto), Toast.LENGTH_SHORT).show();
                        finish();
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Monto inválido", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }

        if (btnCancelar != null) {
            btnCancelar.setOnClickListener(v -> finish());
        }
    }
}