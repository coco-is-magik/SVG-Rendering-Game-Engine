package cocoismagik.datastructures;

import java.util.List;
import com.badlogic.gdx.math.Matrix4;

public class ColoredMeshes {
    public List<ColoredMesh> cMeshes;
    public Matrix4 projMatrix4;
    public ColoredMeshes(Matrix4 projMatrix4, List<ColoredMesh> cMeshes){
        this.cMeshes = cMeshes;
        this.projMatrix4 = projMatrix4;
    }
}
