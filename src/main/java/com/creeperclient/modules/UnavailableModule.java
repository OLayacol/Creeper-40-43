package com.creeperclient.modules;

/**
 * Funcion anunciada que todavia NO tiene implementacion. Aparece en el menu como no disponible (N/A),
 * nunca se puede activar y nunca se guarda como activada: no es un boton decorativo que aparente funcionar.
 */
public final class UnavailableModule extends Module {
    public UnavailableModule(String id, String name, String description, Category category) {
        super(id, name, description, category, false, false);
    }

    @Override
    public String unavailableReason() {
        return "N/A";
    }

    @Override
    public void setEnabled(boolean value) {
        // no hay nada que activar
    }

    @Override
    public void setEnabledSilently(boolean value) {
        // no hay nada que activar
    }
}
