package com.group12.miata.ui;

import com.group12.miata.logic.vehicles.Lane;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleSpecs;

import java.util.List;
import java.util.Map;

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

    // ── Stops (bus & freight) ────────────────────────────────────────────────
    int getBusStopCost();
    int getFreightStopCost();
    UiBuildResult placeBusStop(int x, int y);
    UiBuildResult placeFreightStop(int x, int y);
    boolean removeStop(int x, int y);
    boolean isBusStopAt(int x, int y);
    boolean isFreightStopAt(int x, int y);
    int getBusStopCount();
    int getFreightStopCount();

    // ── Garages ──────────────────────────────────────────────────────────────
    int getGarageCost();
    UiBuildResult placeGarage(int x, int y);
    boolean isGarageAt(int x, int y);

    // ── Fleet / Dealership ───────────────────────────────────────────────────
    /** All available vehicle models with name, type and price. */
    List<VehicleSpecs> getAvailableModels();
    /**
     * Buy the named model and spawn it at the given garage.
     * Deducts cost from economy. Returns ERROR_INSUFFICIENT_FUNDS or ERROR_UNKNOWN on failure.
     */
    UiBuildResult buyAndSpawnVehicle(String modelName, int garageX, int garageY);
    /** Returns current vehicle positions for rendering — map of Lane → Vehicle. */
    Map<Lane, Vehicle> getActiveVehicles();
}
