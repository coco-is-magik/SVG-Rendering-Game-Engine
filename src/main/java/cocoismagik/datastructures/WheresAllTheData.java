package cocoismagik.datastructures;

import java.util.ArrayList;
import java.util.List;

public class WheresAllTheData {
    private WheresAllTheData(){}

    private static List<ColoredMeshes> coloredMeshes = new ArrayList<>();

    /**
     * Adds a ColoredMeshes object to the master list of colored meshes.
     * <p>
     * The ColoredMeshes object is added to the end of the list, and the list
     * is not sorted in any particular order.
     * <p>
     * This method is used by the SVGAssetLoader class after it has successfully loaded
     * an SVG asset and converted it into a list of colored meshes.
     * @param cm The ColoredMeshes object to add to the master list.
     */
    public static void coloredMeshesAdd(ColoredMeshes cm){
        coloredMeshes.add(cm);
    }

    /**
     * Clears and disposes of all ColoredMeshes objects in the master list.
     * <p>
     * This method iterates through each ColoredMeshes object, disposing of
     * each contained ColoredMesh's mesh and then clearing the list of ColoredMeshes.
     * Finally, the master list itself is cleared, releasing all resources.
     */
    public static void coloredMeshesClear(){
        for(ColoredMeshes cm : coloredMeshes){
            for(ColoredMesh m : cm.cMeshes) {
                m.mesh.dispose();
            }
            cm.cMeshes.clear();
        }
        coloredMeshes.clear();
    }

    /**
     * Retrieves the master list of ColoredMeshes objects.
     * <p>
     * This method returns a reference to the internal list of ColoredMeshes,
     * allowing external access to the collection of loaded colored meshes
     * for rendering or other operations.
     * 
     * @return The list of ColoredMeshes objects.
     */
    public static List<ColoredMeshes> coloredMeshesGet(){
        return coloredMeshes;
    }
}
