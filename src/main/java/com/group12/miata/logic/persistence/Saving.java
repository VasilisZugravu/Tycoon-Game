package com.group12.miata.logic.persistence;

public interface Saving {
    boolean SaveGame();
    String GetSaveName();
    void LoadGame();
}
