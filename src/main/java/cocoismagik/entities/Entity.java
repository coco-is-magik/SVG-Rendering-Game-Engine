package cocoismagik.entities;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import cocoismagik.datastructures.AnimInstruction;
import cocoismagik.datastructures.AnimatedSVG;
import cocoismagik.datastructures.ColoredMesh;
import cocoismagik.datastructures.ColoredMeshes;
import cocoismagik.datastructures.WheresAllTheData;
import cocoismagik.fileops.SVGAssetLoader;

public abstract class Entity {

    protected int layer; //dictates order, lower number draws first (or underneath higher numbered entities)
    protected Rectangle viewbox;
    protected float width; //desired dimensions of entity as it appears on screen
    protected float height;
    protected String assetFilePath;
    protected String animationFilePath;
    protected ColoredMeshes coloredMeshes;
    protected ColoredMeshes animatedColoredMeshes;
    protected AnimatedSVG animationFile;
    protected int currentFrame = 0;
    

    public Entity(String assetFilePath, String animationFilePath, int layer) throws IllegalArgumentException, IOException {
        this.animationFilePath = animationFilePath;
        this.assetFilePath = assetFilePath;
        this.layer = layer;
        // SVGAssetLoader pipeline goes here
        coloredMeshes = SVGAssetLoader.loadSvgAsset(assetFilePath);
        if (coloredMeshes == null) {
            Gdx.app.error("Entity",
                "Aborting entity creation. Failed to load SVG asset: " + assetFilePath);
            throw new IllegalArgumentException(
                "Failed loading SVG asset: " + assetFilePath
            );
        }
        // derive the logical size from the projection matrix
        // M00 holds the view‐width scale, M11 the (negative) view‐height scale
        float projW = coloredMeshes.projMatrix4.val[Matrix4.M00];
        float projH = Math.abs(coloredMeshes.projMatrix4.val[Matrix4.M11]);

        this.width  = projW;
        this.height = projH;
        // start at origin; callers can reposition or resize via setters
        this.viewbox = new Rectangle(0, 0, projW, projH);

        // Load the animation file
        if(animationFilePath != null && !animationFilePath.isEmpty()) {
            animationFile = new AnimatedSVG(animationFilePath);
            List<ColoredMesh> copyList = new ArrayList<>();
            for (ColoredMesh cm : coloredMeshes.cMeshes) {
                copyList.add(cm.copy(cm));
            }
            animatedColoredMeshes = new ColoredMeshes(coloredMeshes.projMatrix4, copyList);
        } else {
            animationFile = null;
        }

        // register for rendering
        WheresAllTheData.addEntity(this);
    }

    /**
     * Renders the entity using the provided shader program.
     * <p>
     * This method sets the necessary projection matrix and color uniforms
     * for the shader program, enabling it to correctly transform and color
     * the vertices of the meshes associated with this entity. Each mesh in
     * the entity's collection is rendered with the given shader and its
     * respective render mode.
     * <p>
     * Assumes that shader.bind() has already been called.
     *
     * @param shader The shader program used to render the entity's meshes.
     */
    public void render(ShaderProgram shader){

        // Set the projection matrix uniform inside the shader program
        // This is necessary because the shader program needs to know how
        // to transform the vertices of the mesh into the correct position
        // on the screen.
        shader.setUniformMatrix("u_projTrans", coloredMeshes.projMatrix4);

        // Reset the frames if its frame 0 again
        if(animationFile != null && currentFrame <= 0) {
            List<ColoredMesh> copyList = new ArrayList<>();
            for (ColoredMesh cm : coloredMeshes.cMeshes) {
                copyList.add(cm.copy(cm));
            }

            //Make sure we dont leak
            for(ColoredMesh m : animatedColoredMeshes.cMeshes) {
                m.mesh.dispose();
            }
            animatedColoredMeshes.cMeshes.clear();

            // Reset
            animatedColoredMeshes = new ColoredMeshes(coloredMeshes.projMatrix4, copyList);
        }

        // Loop through each mesh in the list of meshes
        // and render it using the custom shader program
        for (ColoredMesh cm : (animationFile != null && currentFrame > 0) ? animatedColoredMeshes.cMeshes : coloredMeshes.cMeshes) {
            // First calculate the animation, if any
            if(animationFile != null) {

                // Get the current instructions
                for(Map<String, AnimInstruction> instructions : animationFile.getInstructionsForFrame(currentFrame)) {
                    // Match whatever applies to this mesh
                    if(currentFrame > 0 && (instructions.containsKey(cm.label) || instructions.containsKey("all"))){
                        String key = (instructions.containsKey(cm.label)) ? cm.label : "all";
                        AnimInstruction instruction = instructions.get(key);
                        Mesh newMesh = instruction.performInstruction(cm.mesh);
                        cm.mesh.dispose();
                        cm.mesh = newMesh;
                    }
                }

                // Increment frame
                currentFrame = currentFrame+1;
                if (currentFrame >= animationFile.getFrameCount()) {
                    currentFrame = 0;
                }
            }

            // If the shader just takes a_position, might not need any uniforms
            // This is because the shader program can get the position of the
            // vertices directly from the mesh.
            shader.setUniformf("u_color", cm.r, cm.g, cm.b, cm.a);
            cm.mesh.render(shader, cm.renderMode);
        }
    }

    protected void adjustViewbox(Matrix4 transform) {
        this.viewbox.x += transform.val[Matrix4.M03];
        this.viewbox.y += transform.val[Matrix4.M13];
        this.viewbox.width *= transform.val[Matrix4.M00];
        this.viewbox.height *= transform.val[Matrix4.M11];
    }

    public void translate(int x, int y){
        Matrix4 transform = new Matrix4();
        transform.translate(x, y, 0); // translate by 10 units along X, 20 units along Y, and 0 units along Z
        adjustViewbox(transform);
        coloredMeshes.projMatrix4.mul(transform);
    }

    public void scale(float s){
        Matrix4 transform = new Matrix4();
        transform.scale(s, s, 0); // translate by 10 units along X, 20 units along Y, and 0 units along Z
        adjustViewbox(transform);
        coloredMeshes.projMatrix4.mul(transform);
    }

    public void scale(float x, float y){
        Matrix4 transform = new Matrix4();
        transform.scale(x, y, 0); // translate by 10 units along X, 20 units along Y, and 0 units along Z
        adjustViewbox(transform);
        coloredMeshes.projMatrix4.mul(transform);
    }

    public boolean overlaps(float x, float y) {
        return this.viewbox.contains(x, y);
    }

    public int getLayer(){
        return layer;
    }

    public void removeSelf(){
        WheresAllTheData.removeEntity(this);
    }

    protected void clearColoredMeshes(){
        for(ColoredMesh m : coloredMeshes.cMeshes) {
            m.mesh.dispose();
        }
        coloredMeshes.cMeshes.clear();
    }

    public void dispose(){
        if (coloredMeshes != null) {
            clearColoredMeshes();
            coloredMeshes = null;
        }
    }
    
}
