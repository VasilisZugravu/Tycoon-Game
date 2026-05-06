package com.group12.miata.ui;

import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.transport.StopManager;

public interface GameUiController {
    int getMapWidth();
    int getMapHeight();

    UiTile getTileAt(int x, int y);

    UiBuildResult tryBuildRoad(int x, int y);

    int getFunds();
    int getPopulation();
    int getMonthlyIncome();
    String getDisplayDate();
    int getRoadBuildCost();
    void advanceSimulation();
    void addFunds(int amount);

    void setSpeed(UiSpeed speed);
    UiSpeed getCurrentSpeed();

    // ── HUD extras ──────────────────────────────────────────────────────────
    int getTickCount();
    String getSpeedLabel();

    // ── Traffic lights ───────────────────────────────────────────────────────
    int getTrafficLightCost();
    UiBuildResult placeTrafficLight(int x, int y, int phaseDuration);
    boolean isTrafficLightAt(int x, int y);
    int getTrafficLightPhaseDuration(int x, int y);
    boolean setTrafficLightPhaseDuration(int x, int y, int duration);

    // ── Forest road payment ──────────────────────────────────────────────────
    int getForestExtraCost();
    UiBuildResult respondToForestRoadPayment(boolean pay);

    // ── Fleet & stops (Anastasia's feature) ──────────────────────────────────
    FleetManager getFleetManager();
    StopManager getStopManager();
    int getVehicleCount();
    int getGarageCount();
    int getBusStopCount();
    int getFreightStopCount();

    // ── Stop placement ───────────────────────────────────────────────────────
    boolean placeBusStop(int x, int y);
    boolean placeFreightStop(int x, int y);
}
