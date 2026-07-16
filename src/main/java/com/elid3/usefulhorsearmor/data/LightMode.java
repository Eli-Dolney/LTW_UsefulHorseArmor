package com.elid3.usefulhorsearmor.data;

public enum LightMode {
    OFF,
    HEADLIGHTS,
    HALO;

    public LightMode next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
