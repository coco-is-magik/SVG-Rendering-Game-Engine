package cocoismagik.fileops;

import java.util.ArrayList;
import java.util.List;
import java.awt.Color;
import com.kitfox.svg.SVGElement;
import com.kitfox.svg.SVGException;
import com.kitfox.svg.ShapeElement;
import com.kitfox.svg.xml.StyleAttribute;

import cocoismagik.parser.ColorParser;

public class SVGUtils {

    public static final float DEFAULT_STROKE_WIDTH = 1.0f;

    public static final String FILL_ATTR = "fill";
    public static final String STROKE_ATTR = "stroke";

    private SVGUtils() {}

    /**
     * Retrieves the stroke width from a given ShapeElement.
     * <p>
     * This method attempts to extract the "stroke-width" attribute from the 
     * specified ShapeElement's style. If the attribute is present and valid, 
     * it parses and returns the stroke width as a float. If the attribute is 
     * not present or cannot be parsed, it returns a default stroke width of 1.0f.
     * <p>
     * This method assumes that the stroke width is specified in SVG-compatible 
     * units (e.g., pixels).
     *
     * @param shapeElem The ShapeElement from which to retrieve the stroke width.
     * @return The stroke width as a float, or 1.0f if not specified or invalid.
     * @throws SVGException If there is an issue accessing the style attribute.
     */
    public static float getStrokeWidth(ShapeElement shapeElem) throws SVGException {
        // Create a new StyleAttribute for the "stroke-width" property
        StyleAttribute strokeWidthAttr = new StyleAttribute("stroke-width");
        
        // Attempt to retrieve the "stroke-width" attribute from the shape's style
        if (shapeElem.getStyle(strokeWidthAttr)) {
            // If successful, get the attribute value as a string
            String val = strokeWidthAttr.getStringValue();
            try {
                // Attempt to parse the string value as a float
                return Float.parseFloat(val);
            } catch (NumberFormatException e) {
                // If parsing fails, catch the exception and fall through to return the default value
            }
        }
        
        // Return a default stroke width if the attribute is not present or cannot be parsed
        return DEFAULT_STROKE_WIDTH;
    }

    /**
     * Retrieves a list of all SVG elements in the specified element's subtree.
     * This method recursively traverses the element tree and adds all elements
     * to a list, which is returned.
     * <p>
     * The method starts by adding the specified element to the list.
     * Then it gets the children of the element (if any) and recursively calls
     * itself on each of the children. All the elements found in the children's
     * subtrees are added to the list.
     * <p>
     * The method returns the list of all elements found in the subtree.
     *
     * @param elem The starting element for the traversal.
     * @return A list of all elements in the subtree of {@code elem}.
     */
    public static List<SVGElement> getAllElements(SVGElement elem) {
        // The list to store all the elements
        List<SVGElement> list = new ArrayList<>();

        // Start by adding the specified element to the list
        list.add(elem);

        // Get the children of the element (if any)
        @SuppressWarnings("unchecked")
        List<SVGElement> children = elem.getChildren(null);
        if (children != null) {
            // Recursively call this method on each of the children
            for (SVGElement child : children) {
                // Add all the elements found in the child's subtree to the list
                list.addAll(getAllElements(child));
            }
        }
        // Return the list of all elements found in the subtree
        return list;
    }

    
    /**
     * Retrieves the color associated with the specified attribute name for the
     * given ShapeElement. The method returns null if the attribute is not
     * present or if the attribute value is "none".
     *
     * @param shapeElem The ShapeElement from which to retrieve the color.
     * @param attrName The name of the attribute for which to retrieve the color (e.g., "fill" or "stroke").
     * @return The color associated with the attribute, or null if the attribute is not present or if the attribute value is "none".
     * @throws SVGException If there is an issue accessing the style attribute.
     */
    public static Color getColor(ShapeElement shapeElem, String attrName) throws SVGException {
        // Create a new StyleAttribute for the specified attribute name
        StyleAttribute colorAttr = new StyleAttribute(attrName);

        // Attempt to retrieve the attribute from the shape's style
        if (!shapeElem.getStyle(colorAttr)) {
            // If the attribute is not present, return null
            return null;
        }

        // Get the attribute value as a string
        String colorValue = colorAttr.getStringValue();

        // If the attribute value is null, empty, or "none", return null
        if (colorValue == null || colorValue.isEmpty() || "none".equalsIgnoreCase(colorValue)) {
            return null;
        }

        // Parse the string color value as a Color
        return ColorParser.parseColor(colorValue);
    }
    
}
