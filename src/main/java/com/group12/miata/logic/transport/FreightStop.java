package com.group12.miata.logic.transport;

<<<<<<< HEAD
import java.util.*;

public class FreightStop extends StopClass {

    public FreightStop(int x, int y) {
        super(x, y, CargoType.FREIGHT);
    }

    // Simplified constructor compatible with StopManager
    public FreightStop(int x, int y, Object mapOrAnything) {
        super(x, y, CargoType.FREIGHT);
    }

    public Set<FreightType> getIncomingSupported() {
        return EnumSet.allOf(FreightType.class);
    }

    public Set<FreightType> getOutgoingSupported() {
        return Collections.emptySet();
    }

    public int unloadFreight(FreightType type, int amountCarrying) {
        return amountCarrying; // Accept everything for now
    }

    public int loadFreight(FreightType type, int spaceAvailable) {
        return -1; // Nothing to load from a basic stop
    }

    public FreightType getFirstAvailable() {
        return null;
=======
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
        if(attachedIndustry != null) {
            Set<FreightType> acceptedInputs =  attachedIndustry.getInputs();

            if(acceptedInputs.contains(type)){
                return attachedIndustry.incomingMaterial(type, amountCarrying);
            }
            return 0; // for the time being, we might implement an explicit unsupported message
        }
        else if(attachedCity != null) {
            if(attachedCity.receiveFreight(type, amountCarrying)){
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

    public FreightType getFirstAvailable () {
        if (attachedIndustry == null) {
            return null;
        }
        Set<FreightType> providedOutputs =  attachedIndustry.getOutputs();
        return providedOutputs.iterator().next();
>>>>>>> develop
    }
}
