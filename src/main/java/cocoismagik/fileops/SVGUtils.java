package cocoismagik.fileops;

import cocoismagik.color.ColorParser;
import com.kitfox.svg.ShapeElement;
import com.kitfox.svg.SVGElement;
import com.kitfox.svg.SVGException;
import com.kitfox.svg.xml.StyleAttribute;
import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

public class SVGUtils {

    public static final float DEFAULT_STROKE_WIDTH = 1.0f;

    public static final String FILL_ATTR = "fill";
    public static final String STROKE_ATTR = "stroke";
    private static final Pattern RGBA_HEX_PATTERN = Pattern.compile("^#[0-9A-Fa-f]{8}$");
    private static final Set<String> ALLOWED_TAGS = new HashSet<>(Arrays.asList("svg", "defs", "pattern", "polygon"));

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

    /**
     * Validates the given SVG content.
     * 
     * The method checks that the SVG content is not empty, and that it can be
     * parsed into a valid DOM document. It also checks that the root element is
     * a valid <svg> element, and that it contains no invalid or unsupported
     * elements.
     * 
     * If the SVG content is valid, the method returns the original content.
     * Otherwise, it throws an IllegalArgumentException with a message
     * describing the error.
     * 
     * @param svgContent The SVG content to validate.
     * @return The original content if it is valid, otherwise an exception is thrown.
     * @throws IllegalArgumentException If the SVG content is invalid.
     */
    public static String validateSvg(String svgContent) throws IllegalArgumentException{
        if (svgContent == null || svgContent.trim().isEmpty()) {
            throw new IllegalArgumentException("SVG content is empty.");
        }
        
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Document doc;
        try {
            DocumentBuilder builder = factory.newDocumentBuilder();
            doc = builder.parse(new ByteArrayInputStream(svgContent.getBytes("UTF-8")));
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new IllegalArgumentException("Error parsing SVG content: " + e.getMessage(), e);
        }
        
        // Ensure the root element is <svg>
        Element root = doc.getDocumentElement();
        if (!"svg".equals(root.getTagName())) {
            throw new IllegalArgumentException("The root element must be <svg>.");
        }
        
        // Recursively validate the SVG elements.
        validateElement(root);
        
        // If all checks pass, return the original content.
        return svgContent;
    }

    /**
     * Recursively validates an SVG element tree. It checks that the element names
     * are valid, and that the required attributes exist and are valid.
     * 
     * @param element The element to validate.
     * @throws IllegalArgumentException If any of the elements are invalid, or if the elements are not allowed.
     */
    private static void validateElement(Element element) {
        // Allowed element names: svg, defs, pattern, polygon.
        String tag = element.getTagName();
        if (!ALLOWED_TAGS.contains(tag)) {
            throw new IllegalArgumentException("Element <" + tag + "> is not allowed.");
        }
        
        // For a <pattern>, ensure the required numeric attributes exist.
        if ("pattern".equals(tag)) {
            validateNumericAttribute(element, "x");
            validateNumericAttribute(element, "y");
            validateNumericAttribute(element, "width");
            validateNumericAttribute(element, "height");
        }
        
        // For a <polygon>, ensure the 'points' attribute exists.
        if ("polygon".equals(tag)) {
            if (!element.hasAttribute("points") || element.getAttribute("points").trim().isEmpty()) {
                throw new IllegalArgumentException("A <polygon> element must have a non-empty 'points' attribute.");
            }
        }
        
        // For any element with a fill attribute, ensure the color is a valid RGBA hex code.
        if (element.hasAttribute("fill")) {
            String fillValue = element.getAttribute("fill");
            if (!RGBA_HEX_PATTERN.matcher(fillValue).matches()) {
                throw new IllegalArgumentException("Element <" + tag + "> has an invalid fill color: " 
                        + fillValue + ". Expected RGBA hex code in the format '#RRGGBBAA'.");
            }
        }
        
        // Recursively validate child elements.
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child instanceof Element) {
                validateElement((Element) child);
            }
        }
    }

    /**
     * Ensures that the given element has a valid numeric attribute with the given name.
     * 
     * @param element The element to validate.
     * @param attrName The name of the attribute to validate.
     * @throws IllegalArgumentException If the attribute is missing or non-numeric.
     */
    private static void validateNumericAttribute(Element element, String attrName) {
        if (!element.hasAttribute(attrName)) {
            throw new IllegalArgumentException("Element <" + element.getTagName() 
                    + "> must have a '" + attrName + "' attribute.");
        }
        String value = element.getAttribute(attrName).trim();
        try {
            Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Attribute '" + attrName + "' of element <" 
                    + element.getTagName() + "> must be a valid number. Found: " + value);
        }
    }
    
}
