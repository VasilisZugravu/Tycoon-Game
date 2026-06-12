package com.group12.miata.logic.transport;

import com.group12.miata.logic.city.City;
import com.group12.miata.logic.industries.Industry;
import com.group12.miata.map.GameMap;

import java.util.*;

public class FreightStop extends StopClass {
    private Industry attachedIndustry;
    private City attachedCity;


    public FreightStop(int x, int y, GameMap map) {
        super(x, y, CargoType.FREIGHT);

        Industry i = map.getIndustryAt(x, y);
        City c = map.getCityAt(x, y);
        if (i != null) {
            attachedIndustry = i;
        }
        else if (c != null) {
            attachedCity = c;
        }
    }

    public Set<FreightType> getIncomingSupported() {
        if(attachedIndustry != null){
            return attachedIndustry.getInputs();
        }
        else if(attachedCity != null) {
            return EnumSet.allOf(FreightType.class);
        }
        else{
            return Collections.emptySet();
        }
    }

    public Set<FreightType> getOutgoingSupported() {
        if(attachedIndustry != null){
            return attachedIndustry.getOutputs();
        }
        else{
            return Collections.emptySet(); // Cities don't produce anything anyways
        }
    }

    public int unloadFreight(FreightType type, int amountCarrying) {
        return unloadFreight(type, amountCarrying, 1.0);
    }

    /**
     * Unloads cargo; city deliveries are paid at the base price scaled by
     * {@code payMultiplier} (longer hauls pay more, Transport Tycoon style).
     */
    public int unloadFreight(FreightType type, int amountCarrying, double payMultiplier) {
        if(attachedIndustry != null) {
            Set<FreightType> acceptedInputs =  attachedIndustry.getInputs();

            if(acceptedInputs.contains(type)){
                return attachedIndustry.incomingMaterial(type, amountCarrying);
            }
            return 0; // for the time being, we might implement an explicit unsupported message
        }
        else if(attachedCity != null) {
            if(attachedCity.receiveFreight(type, amountCarrying, payMultiplier)){
                return amountCarrying;
            }
            return 0;
        }
        else{ return 0; }
    }

    public int loadFreight(FreightType type, int spaceAvailable) {
        if(attachedIndustry != null) {
            Set<FreightType> providedOutputs =  attachedIndustry.getOutputs();

            if(providedOutputs.contains(type)){
                return attachedIndustry.outgoingMaterial(type, spaceAvailable);
            }
            else{
                return -1;
            }
        }
        else if (attachedCity != null) {
            return 0;
        }
        return 0;
    }

    public FreightType offerMaterialType() {
        if (attachedIndustry == null) {
            return null;
        }

        Set<FreightType> providedOutputs =  attachedIndustry.getOutputs();
        FreightType best = null;
        int bestStored = 0;

        for (FreightType type : providedOutputs) {
            int stored = attachedIndustry.getStoredAmount(type);

            if (stored > bestStored){
                bestStored=stored;
                best = type;
            }
        }

        if  (bestStored > 0) {
            return best;
        }
        return null;
    }

    public Industry getAttachedIndustry() {
        return attachedIndustry;
    }

    public City getAttachedCity() {
        return attachedCity;
    }
}
