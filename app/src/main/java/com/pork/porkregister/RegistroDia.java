package com.pork.porkregister;

public class RegistroDia {
    private String fecha;
    private double montoTotal;

    // Constructor vacío requerido por Gson
    public RegistroDia() {
    }

    // Constructor principal
    public RegistroDia(String fecha, double montoTotal) {
        this.fecha = fecha;
        this.montoTotal = montoTotal;
    }

    // Métodos Getters para poder leer los datos después
    public String getFecha() {
        return fecha;
    }

    public double getMontoTotal() {
        return montoTotal;
    }
}