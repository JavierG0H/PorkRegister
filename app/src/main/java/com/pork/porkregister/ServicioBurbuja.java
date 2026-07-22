package com.pork.porkregister;

import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences; // IMPORTANTE: Agregado para leer la memoria
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

public class ServicioBurbuja extends Service {
    private WindowManager windowManager;
    private View burbujaView;
    private long tiempoPresionado;

    // Variables para actualizar el monto
    private TextView tvMontoBurbuja;
    private SharedPreferences sharedPreferences;
    private SharedPreferences.OnSharedPreferenceChangeListener listener;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        burbujaView = LayoutInflater.from(this).inflate(R.layout.burbuja_layout, null);

        // --- 1. LÓGICA DE ACTUALIZACIÓN EN TIEMPO REAL ---
        tvMontoBurbuja = burbujaView.findViewById(R.id.tvMontoBurbuja); // Asegúrate que tu XML tenga este ID
        sharedPreferences = getSharedPreferences("PorkRegisterPrefs", MODE_PRIVATE);

        // Pinta el monto apenas nace la burbuja
        actualizarTextoBurbuja();

        // Se queda vigilando por si agregas una carrera
        listener = (prefs, key) -> {
            if ("total_acumulado".equals(key)) {
                actualizarTextoBurbuja();
            }
        };
        sharedPreferences.registerOnSharedPreferenceChangeListener(listener);
        // ---------------------------------------------------

        // Configuración para que flote sobre otras apps
        final WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 100;
        params.y = 100;

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        windowManager.addView(burbujaView, params);

        // Lógica para MOVER la burbuja con el dedo
        burbujaView.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        tiempoPresionado = System.currentTimeMillis(); // Guardamos la hora exacta del toque
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX + (int) (event.getRawX() - initialTouchX);
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);
                        windowManager.updateViewLayout(burbujaView, params);
                        return true;

                    case MotionEvent.ACTION_UP:
                        float diferenciaX = Math.abs(event.getRawX() - initialTouchX);
                        float diferenciaY = Math.abs(event.getRawY() - initialTouchY);
                        long duracionToque = System.currentTimeMillis() - tiempoPresionado;

                        // Si casi no movió el dedo, es una pulsación (Clic)
                        if (diferenciaX < 10 && diferenciaY < 10) {

                            if (duracionToque > 1000) {
                                // -> ACCIÓN A: TOQUE LARGO (Más de 1 segundo) -> CERRAR BURBUJA
                                Toast.makeText(ServicioBurbuja.this, "Burbuja cerrada", Toast.LENGTH_SHORT).show();
                                stopSelf(); // Cierra el servicio limpiamente sin tocar tus SharedPreferences
                            } else {
                                // -> ACCIÓN B: TOQUE RÁPIDO -> ABRIR DIÁLOGO RÁPIDO
                                Intent intent = new Intent(ServicioBurbuja.this, DialogoRapidoActivity.class);
                                // Banderas OBLIGATORIAS para Android 15
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                                ServicioBurbuja.this.startActivity(intent);
                            }
                        }
                        return true;
                }
                return false;
            }
        });
    }

    // --- 2. MÉTODO QUE REESCRIBE EL NÚMERO ---
    private void actualizarTextoBurbuja() {
        if (tvMontoBurbuja != null && sharedPreferences != null) {
            float total = sharedPreferences.getFloat("total_acumulado", 0.0f);
            tvMontoBurbuja.setText(String.format(java.util.Locale.getDefault(), "S/ %.2f", total));
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        // 1. Apagamos el vigilante de memoria
        if (sharedPreferences != null && listener != null) {
            sharedPreferences.unregisterOnSharedPreferenceChangeListener(listener);
        }

        // 2. Removemos la vista gráfica del sistema
        if (windowManager != null && burbujaView != null) {
            windowManager.removeView(burbujaView);
        }
    }
}