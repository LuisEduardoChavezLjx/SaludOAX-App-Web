package com.saludoax.backend.model;

public enum Gravedad {
    ROJO(1, 40),
    NARANJA(2, 40),
    AMARILLO(3, 25),
    VERDE(4, 15),
    AZUL(5, 10);

    private final int nivel;
    private final int duracionMin;

    Gravedad(int nivel, int duracionMin) {
        this.nivel = nivel;
        this.duracionMin = duracionMin;
    }

    public int getNivel() { return nivel; }

    public int getDuracionMin() { return duracionMin; }

    public Gravedad unNivelMasGrave() {
        return this == ROJO ? ROJO : values()[ordinal() - 1];
    }

    public int nivelesMenosGraveQue(Gravedad otra) {
        return nivel - otra.nivel;
    }
}
