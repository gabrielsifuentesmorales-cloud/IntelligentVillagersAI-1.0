
package com.intelligentvillagers.profession;

public enum ProfessionType {

    NONE("Sin profesión"),
    FARMER("Agricultor"),
    MINER("Minero"),
    BUILDER("Constructor"),
    STORAGE_MANAGER("Almacenista"),
    GUARD("Guardia");

    private final String displayName;

    ProfessionType(String displayName) {
        this.displayName = displayName;
    }

    // Obtener el nombre visible de la profesión
    public String getDisplayName() {
        return displayName;
    }

    // Comprobar si el aldeano tiene una profesión
    public boolean hasProfession() {
        return this != NONE;
    }
}
