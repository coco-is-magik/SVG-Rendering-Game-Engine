package cocoismagik.datastructures;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.math.Matrix3;
import com.badlogic.gdx.math.Vector2;

public class AnimInstruction {

    private final boolean isEditInstruction;
    private final Matrix3 matrix;
    private final String[] editInstructions;

    public AnimInstruction(String instruction) throws IllegalArgumentException {
        if (instruction.contains(" edit ")) {
            // handle edit
            isEditInstruction = true;
            this.editInstructions = getEditParameters(instruction);
            this.matrix = null;
        } else {
            isEditInstruction = false;
            this.editInstructions = null;
            String[] parts = instruction.trim().split("\\s+");
            float[] params = extractMatrixParams(parts[1], parts);
            this.matrix = buildMatrix(parts[1], params);
        }
    }


    /**
     * Extracts the parameters for an edit command from a given line of input.
     *
     * @param editInstruction the line of input containing the edit command
     * @return the edit parameters as a string array
     * @throws IllegalArgumentException if the edit block is malformed
     */
    private String[] getEditParameters(String editInstruction) {
        // Find the bounds of the <…> block
        int lt = editInstruction.indexOf('<');
        int gt = editInstruction.lastIndexOf('>');
        if (lt < 0 || gt < 0 || gt <= lt) {
            throw new IllegalArgumentException("Malformed edit block in line: " + editInstruction);
        }
        // Extract only the contents between the brackets (no '<' or '>')
        String editParams = editInstruction.substring(lt + 1, gt).trim();
        // e.g. editParams == "e,e a1,a1" or "a2,a0"
        // Save editParams for later execution
        return editParams.split("\\s+");
    }

    /**
     * Extracts the parameters for a given matrix command.
     *
     * @param type the matrix command type
     * @param tokens the tokens of the instruction
     * @return the matrix parameters as a float array
     * @throws IllegalArgumentException if the command type is invalid or
     *                                  if the number of parameters is incorrect
     */
    private float[] extractMatrixParams(String type, String[] tokens) {
        switch (type) {
            case "translate":
                // tokens = [ target, "translate", dx, dy ]
                if (tokens.length != 4)
                    throw new IllegalArgumentException("translate needs 2 params");
                return new float[] {
                    Float.parseFloat(tokens[2]),
                    Float.parseFloat(tokens[3])
                };

            case "scale":
                // tokens = [ target, "scale", sx, sy ]
                if (tokens.length != 4)
                    throw new IllegalArgumentException("scale needs 2 params");
                return new float[] {
                    Float.parseFloat(tokens[2]),
                    Float.parseFloat(tokens[3])
                };

            case "rotate":
                // tokens = [ target, "rotate", theta, cx, cy ]
                if (tokens.length != 5)
                    throw new IllegalArgumentException("rotate needs 3 params");
                int theta = Integer.parseInt(tokens[2]);
                if (theta < 0 || theta > 359)
                    throw new IllegalArgumentException("rotate angle must be 0–359");
                return new float[] {
                    (float)theta,
                    Float.parseFloat(tokens[3]),
                    Float.parseFloat(tokens[4])
                };

            case "skewX":
                // tokens = [ target, "skewX", alpha ]
                if (tokens.length != 3)
                    throw new IllegalArgumentException("skewX needs 1 param");
                return new float[] {
                    Float.parseFloat(tokens[2])
                };

            case "skewY":
                // tokens = [ target, "skewY", beta ]
                if (tokens.length != 3)
                    throw new IllegalArgumentException("skewY needs 1 param");
                return new float[] {
                    Float.parseFloat(tokens[2])
                };

            case "reset":
                // tokens = [ target, "reset" ]
                if (tokens.length != 2)
                    throw new IllegalArgumentException("reset takes no params");
                return new float[0];

            default:
                throw new IllegalArgumentException("Not a matrix command: " + type);
        }
    }

    /**
     * Builds a 3x3 transformation matrix for a given type of transformation with
     * the given parameters.
     *
     * @param type the type of transformation: "translate", "scale", "rotate",
     *             "skewX", "skewY", or "reset"
     * @param params the transformation parameters:
     *               - for "translate", dx and dy;
     *               - for "scale", sx and sy;
     *               - for "rotate", theta, cx, and cy;
     *               - for "skewX" and "skewY", alpha and beta, respectively;
     *               - for "reset", no parameters
     * @return the transformation matrix
     * @throws IllegalArgumentException if the transformation type is unknown
     */
    private Matrix3 buildMatrix(String type, float... params) {
        Matrix3 m = new Matrix3();
        m.idt();  // start from the identity

        switch (type) { 
        case "translate":
            // dx = params[0], dy = params[1]
            m.translate(params[0], params[1]);
            break;

        case "scale":
            // sx = params[0], sy = params[1]
            m.scale(params[0], params[1]);
            break;

        case "rotate":
            // theta = params[0], cx = params[1], cy = params[2]
            float theta = params[0];
            float cx = params[1], cy = params[2];
            // 1) move pivot to origin, 2) rotate, 3) move back
            m.translate(cx, cy)
            .rotate(theta)
            .translate(-cx, -cy);
            break;

        case "skewX":
            // alpha = params[0]
            float alpha = params[0];
            // tan(α) goes in the M10 slot of a 3×3:
            m.val[Matrix3.M10] = (float)Math.tan(Math.toRadians(alpha));
            break;

        case "skewY":
            // beta = params[0]
            float beta = params[0];
            // tan(β) goes in the M01 slot
            m.val[Matrix3.M01] = (float)Math.tan(Math.toRadians(beta));
            break;

        case "reset":
            // identity → nothing more to do
            break;

        default:
            throw new IllegalArgumentException("Unknown transform type: " + type);
        }

        return m;
    }



    /**
     * Performs the given instruction on each vertex in baseVerts, either by
     * applying a matrix transformation or by performing a manual edit.
     *
     * @param baseVerts the list of vertices to transform
     * @return a new list of vertices with the instruction applied
     * @throws IllegalArgumentException if the instruction is invalid
     */
    public List<Vector2> performInstruction(List<Vector2> baseVerts){
        if(this.isEditInstruction){
            return performManualEdit(baseVerts);
        } else {
            return performMatrixTransform(baseVerts);
        }
    }

    /**
     * Performs a manual edit on each vertex in baseVerts using the instructions
     * stored in this.editInstructions.
     *
     * @param baseVerts the list of vertices to edit
     * @return a new list of vertices with the manual edits applied
     * @throws IllegalArgumentException if an edit instruction is invalid
     */
    private List<Vector2> performManualEdit(List<Vector2> baseVerts){
        List<Vector2> out = new ArrayList<>(baseVerts.size());
        for (int i = 0; i < baseVerts.size(); i++) {
            Vector2 v0 = baseVerts.get(i);
            float x = v0.x;
            float y = v0.y;

            if (i < this.editInstructions.length) {
                String[] comps = this.editInstructions[i].split(",", 2);
                if (comps.length != 2) {
                    throw new IllegalArgumentException(
                        "Invalid edit instruction at index " + i + ": " + this.editInstructions[i]
                    );
                }
                String ix = comps[0], iy = comps[1];
                // X component
                if (ix.startsWith("a")) {
                    x += Float.parseFloat(ix.substring(1));
                } else if (ix.startsWith("m")) {
                    x *= Float.parseFloat(ix.substring(1));
                } // 'e' → no change

                // Y component
                if (iy.startsWith("a")) {
                    y += Float.parseFloat(iy.substring(1));
                } else if (iy.startsWith("m")) {
                    y *= Float.parseFloat(iy.substring(1));
                } // 'e' → no change
            }

            out.add(new Vector2(x, y));
        }
        return out;
    }

    /**
     * Applies the given transformation matrix to each vertex in the list of input vertices and returns a new list of
     * transformed vertices. The original vertices are not mutated.
     *
     * @param baseVerts the original list of vertices to transform
     * @return a new list of vertices with the matrix transformation applied
     */
    private List<Vector2> performMatrixTransform(List<Vector2> baseVerts){
        List<Vector2> transformed = new ArrayList<>(baseVerts.size());
        for (Vector2 v : baseVerts) {
            // Create a copy so we don't mutate the original vertex
            Vector2 vCopy = new Vector2(v);
            // Apply the matrix transform in-place
            vCopy.mul(this.matrix);
            transformed.add(vCopy);
        }
        return transformed;
    }

    /**
     * Applies the instruction to the given mesh in-place.
     * Does not mutate the original mesh.
     *
     * @param mesh the input mesh to transform
     * @return a new mesh with the instruction applied
     * @throws IllegalArgumentException if the mesh does not contain a Position attribute
     */
    public Mesh performInstruction(Mesh mesh) {
        // Make a copy to prevent affecting original
        Mesh meshCopy = mesh.copy(false);

        // Work in FLOATS, not bytes
        VertexAttributes attrs = meshCopy.getVertexAttributes();
        int floatsPerVertex = attrs.vertexSize / Float.BYTES; // e.g., 2 if only XY

        VertexAttribute posAttr = meshCopy.getVertexAttribute(VertexAttributes.Usage.Position);
        if (posAttr == null) {
            throw new IllegalArgumentException("Mesh has no Position attribute");
        }
        int posOffsetFloats = posAttr.offset / Float.BYTES;   // convert offset bytes to floats

        int numVerts = meshCopy.getNumVertices();

        // Allocate exactly numVerts * floatsPerVertex
        float[] buffer = new float[numVerts * floatsPerVertex];
        meshCopy.getVertices(/*srcOffset*/ 0,
                            /*count     */ buffer.length,
                            /*dst       */ buffer,
                            /*dstOffset */ 0);

        // apply either matrix or edit
        if (isEditInstruction) {
            applyEditInPlace(buffer, numVerts, floatsPerVertex, posOffsetFloats);
        } else {
            applyMatrixInPlace(buffer, numVerts, floatsPerVertex, posOffsetFloats);
        }

        // write it back
        meshCopy.setVertices(buffer, 0, buffer.length);

        return meshCopy;
    }

    /**
     * Applies the given transformation matrix to the vertex positions in the buffer in-place.
     *
     * @param buf the buffer containing the vertex positions
     * @param numVerts the number of vertices in the buffer
     * @param stride the number of floats per vertex (usually 2 for XY positions)
     * @param offset the offset in floats from the start of the buffer to the first vertex
     */
    private void applyMatrixInPlace(float[] buf, int numVerts, int stride, int offset) {
        // We have a Matrix3 called `matrix`
        Vector2 temp = new Vector2();
        for (int i = 0; i < numVerts; i++) {
            int base = i * stride + offset;
            // load
            temp.set(buf[base], buf[base+1]);
            // transform
            temp.mul(matrix);
            // store
            buf[base]   = temp.x;
            buf[base+1] = temp.y;
        }
    }

    /**
     * Applies the stored edit instructions to the vertex positions in the buffer in-place.
     *
     * @param buf the buffer containing the vertex positions
     * @param numVerts the number of vertices in the buffer
     * @param stride the number of floats per vertex (usually 2 for XY positions)
     * @param offset the offset in floats from the start of the buffer to the first vertex
     */
    private void applyEditInPlace(float[] buf, int numVerts, int stride, int offset) {
        for (int i = 0; i < numVerts; i++) {
            int base = i * stride + offset;
            float x = buf[base], y = buf[base+1];
            if (i < editInstructions.length) {
                String[] comps = editInstructions[i].split(",",2);
                String ix = comps[0], iy = comps[1];
                if (ix.startsWith("a")) x += Float.parseFloat(ix.substring(1));
                else if (ix.startsWith("m")) x *= Float.parseFloat(ix.substring(1));
                if (iy.startsWith("a")) y += Float.parseFloat(iy.substring(1));
                else if (iy.startsWith("m")) y *= Float.parseFloat(iy.substring(1));
            }
            buf[base]   = x;
            buf[base+1] = y;
        }
    }
    
}
