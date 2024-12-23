package cocoismagik.datastructures;

import com.badlogic.gdx.graphics.Mesh;

import cocoismagik.fileops.MeshConverter;

import java.awt.Color;
import org.locationtech.jts.geom.Polygon;

public class ColoredMesh {
    public Mesh mesh;
    public float r, g, b, a;
    public int renderMode; // e.g. GL20.GL_TRIANGLES or GL20.GL_LINES

    public ColoredMesh(Mesh mesh, float r, float g, float b, float a, int renderMode) {
        this.mesh = mesh;
        this.r = r;
        this.g = g;
        this.b = b;
        this.a = a;
        this.renderMode = renderMode;
    }

    public ColoredMesh(Mesh mesh, Color c, int renderMode) {
        this(mesh, c.getRed()/255f, c.getGreen()/255f, c.getBlue()/255f, c.getAlpha()/255f, renderMode);
    }

    public ColoredMesh(Polygon polygon, Color c, int renderMode) {
        this(MeshConverter.triangulationResultToMesh(new EarcutTriangulationResult(polygon)), c, renderMode);
    }

}
