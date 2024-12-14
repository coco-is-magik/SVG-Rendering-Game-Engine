package cocoismagik.datastructures;

import com.badlogic.gdx.graphics.Mesh;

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
}
