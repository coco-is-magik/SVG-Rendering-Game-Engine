package cocoismagik.datastructures;

import com.badlogic.gdx.graphics.Mesh;
import cocoismagik.fileops.MeshConverter;
import java.awt.Color;
import org.locationtech.jts.geom.Polygon;

public class ColoredMesh {
    public Mesh mesh;
    public float r, g, b, a;
    public int renderMode; // e.g. GL20.GL_TRIANGLES or GL20.GL_LINES
    public String label;

    public ColoredMesh(String label,Mesh mesh, float r, float g, float b, float a, int renderMode) {
        this.label = label;
        this.mesh = mesh;
        this.r = r;
        this.g = g;
        this.b = b;
        this.a = a;
        this.renderMode = renderMode;
    }

    public ColoredMesh(String label, Mesh mesh, Color c, int renderMode) {
        this(label, mesh, c.getRed()/255f, c.getGreen()/255f, c.getBlue()/255f, c.getAlpha()/255f, renderMode);
    }

    public ColoredMesh(String label, Polygon polygon, Color c, int renderMode) {
        this(label, MeshConverter.triangulationResultToMesh(new EarcutTriangulationResult(polygon)), c, renderMode);
    }

    public ColoredMesh copy(ColoredMesh cm){
        return new ColoredMesh(cm.label, cm.mesh.copy(false), cm.r, cm.g, cm.b, cm.a, cm.renderMode);
    }

}
