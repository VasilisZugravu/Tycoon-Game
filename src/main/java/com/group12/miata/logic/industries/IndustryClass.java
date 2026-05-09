package com.group12.miata.logic.industries;

import com.group12.miata.engine.TickContext;
import com.group12.miata.engine.Tickable;
import com.group12.miata.logic.transport.FreightType;
import com.group12.miata.map.IndustryType;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class IndustryClass implements Industry, Tickable {
    private static final int incomingStorageLimit = 30;
    private static final int outgoingStorageLimit = 20;

    private final IndustryDefinition definition;
    private final Map<FreightType, Integer> incomingStorage;
    private final Map<FreightType, Integer> outgoingStorage;

    private long nextTick = 0;

    public IndustryClass(IndustryType type) {
        this.definition = AllIndustries.getDefinition(type);
        this.incomingStorage = new HashMap<>();
        this.outgoingStorage = new HashMap<>();

        for (FreightType incomingType : this.definition.inputs().keySet()) {
            incomingStorage.put(incomingType, 0); // They will begin empty
        }

        for (FreightType outgoingType : this.definition.outputs().keySet()) {
            outgoingStorage.put(outgoingType, 0);
        }
    }

    @Override
    public long getTickInterval() {
        return definition.productionTicks();
    }

    @Override
    public long getNextTick(){
        return nextTick;
    }

    @Override
    public void setNextTick(long tick){
        this.nextTick = tick;
    }

    @Override
    public void onTick(TickContext context){
        if (definition.kind()==IndustryKind.NONE) return;

        boolean sufficientResources = true;
        boolean sufficientStorage = true;

        for (Map.Entry<FreightType, Integer> requiredMaterial : definition.inputs().entrySet()) {
            FreightType type = requiredMaterial.getKey();
            int requiredAmount = requiredMaterial.getValue();
            int storedAmount = incomingStorage.getOrDefault(type, 0);

            if (storedAmount < requiredAmount) {
                sufficientResources = false;
                break; // one missing input is enough to block production
            }
        }

        for (Map.Entry<FreightType, Integer> producedMaterial : definition.outputs().entrySet()) {
            FreightType type = producedMaterial.getKey();
            int producedAmount = producedMaterial.getValue();
            int storedAmount = outgoingStorage.getOrDefault(type, 0);

            int freeSpace = outgoingStorageLimit - storedAmount;
            if(freeSpace < producedAmount){
                sufficientStorage = false;
                break; // Design choice to force the player to not skip any of the outputs: will stop production even if one of the "storages" are full
            }
        }

        if (sufficientResources && sufficientStorage) {
            // Consume materials
            for (Map.Entry<FreightType, Integer> requiredMaterial : definition.inputs().entrySet()) {
                FreightType type = requiredMaterial.getKey();
                int requiredAmount = requiredMaterial.getValue();
                incomingStorage.put(type, incomingStorage.get(type) - requiredAmount);
            }

            // Produce materials
            for (Map.Entry<FreightType, Integer> producedMaterial : definition.outputs().entrySet()) {
                FreightType type = producedMaterial.getKey();
                int producedAmount = producedMaterial.getValue();
                outgoingStorage.put(type, outgoingStorage.get(type) + producedAmount);
            }
        }
    }

    // Operations
    @Override
    public int incomingMaterial(FreightType type, int amount) {
        if (definition.kind()==IndustryKind.HARVESTER){
            return 0;
        }
        if (!incomingStorage.containsKey(type)) {
            return -1;
        }

        int availableSpace = incomingStorageLimit - incomingStorage.get(type);
        if (availableSpace == 0) {
            return 0; // Full
        }

        int receivedAmount = Math.min(amount, availableSpace);
        incomingStorage.put(type, incomingStorage.get(type) + receivedAmount);
        return receivedAmount;
    }

    @Override
    public int outgoingMaterial(FreightType type, int amount) {
        if (!outgoingStorage.containsKey(type)) {
            return -1;
        }

        int currentStock = outgoingStorage.get(type);
        if (currentStock == 0) {
            return 0;
        }

        int providedAmount = Math.min(amount, currentStock);
        outgoingStorage.put(type, currentStock - providedAmount);
        return providedAmount;
    }

    // Informational methods
    @Override
    public IndustryType getType() {
        return definition.type();
    }

    @Override
    public IndustryKind getKind() {
        return definition.kind(); // Probably the UI will use different icons on the popup info display?
    }

    @Override
    public Set<FreightType> getInputs() {
        return definition.inputs().keySet();
    }

    @Override
    public Set<FreightType> getOutputs() {
        return definition.outputs().keySet();
    }

    @Override
    public int getEmptySpace(FreightType type) {
        if (definition.kind()==IndustryKind.HARVESTER){
            return 0;  // Harvesters only produce
        }
        if (!incomingStorage.containsKey(type)) {
            return -1; // Invalid freight type for this industry
        }
        return incomingStorageLimit-incomingStorage.get(type);
    }

    @Override
    public int getStoredAmount(FreightType type) {
        if (!outgoingStorage.containsKey(type)) {
            return -1;
        }
        return outgoingStorage.get(type);
    }

    public Map<FreightType, Integer> exportIncomingStorage() {
        return new HashMap<>(incomingStorage);
    }

    public Map<FreightType, Integer> exportOutgoingStorage() {
        return new HashMap<>(outgoingStorage);
    }

    public void restoreStorage(Map<FreightType, Integer> incoming, Map<FreightType, Integer> outgoing) {
        if (incoming != null) {
            for (FreightType type : incomingStorage.keySet()) {
                Integer value = incoming.get(type);
                incomingStorage.put(type, value == null ? 0 : Math.max(0, value));
            }
        }

        if (outgoing != null) {
            for (FreightType type : outgoingStorage.keySet()) {
                Integer value = outgoing.get(type);
                outgoingStorage.put(type, value == null ? 0 : Math.max(0, value));
            }
        }
    }
}
