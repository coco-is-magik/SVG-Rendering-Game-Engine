package cocoismagik.datastructures;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import cocoismagik.entities.Entity;

public class WheresAllTheData {
    private WheresAllTheData() {}

    private static final List<Entity> activeEntities = new ArrayList<>();

    /**
     * Adds an entity to the global list and keeps it sorted by layer.
     */
    public static void addEntity(Entity e) {
        activeEntities.add(e);
        activeEntities.sort(Comparator.comparingInt(Entity::getLayer));
    }

    /**
     * Removes an entity from the global list.
     */
    public static void removeEntity(Entity e) {
        activeEntities.remove(e);
    }

    /**
     * Retrieves the list of active entities (sorted by layer).
     */
    public static List<Entity> getActiveEntities() {
        return activeEntities;
    }

    /**
     * Clears all entities and disposes them.
     */
    public static void clearAll() {
        for (Entity e : new ArrayList<>(activeEntities)) {
            e.dispose();
        }
        activeEntities.clear();
    }
}
