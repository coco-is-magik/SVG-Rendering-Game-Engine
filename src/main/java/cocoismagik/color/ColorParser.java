package cocoismagik.color;

import java.awt.Color;

public class ColorParser {

    private ColorParser() {}

    /**
     * Parses a color value given as a string, and returns a Color object for
     * the parsed color. The method supports the following color formats:
     * <ul>
     *   <li>Hexadecimal color values: These are specified as a string of the
     *       form "#rrggbb", where "rr", "gg", and "bb" are the red, green, and
     *       blue components of the color, respectively, specified as two-digit
     *       hexadecimal numbers. For example, "#ff0000" represents the color
     *       red.
     *   </li>
     *   <li>RGB color values: These are specified as a string of the form
     *       "rgb(rrr,ggg,bbb)", where "rrr", "ggg", and "bbb" are the red,
     *       green, and blue components of the color, respectively, specified
     *       as three-digit decimal numbers. For example, "rgb(255,0,0)"
     *       represents the color red.
     *   </li>
     *   <li>Named color values: The method supports the following named color
     *       values: "blue", "green", "red", "black", and "white". For example,
     *       "red" represents the color red.
     *   </li>
     * </ul>
     * If the specified color value is not recognized, the method returns
     * Color.BLACK.
     *
     * @param value The color value to parse, specified as a string.
     * @return A Color object for the parsed color.
     */
    public static Color parseColor(String value) {
        // Trim leading and trailing whitespace from the color value
        value = value.trim().toLowerCase();
        
        // Check if the color value is a hexadecimal color value
        if (value.startsWith("#")) {
            // If so, parse the color value as a hexadecimal color value
            return parseHexColor(value);
        }
        
        // Check if the color value is an RGB color value
        if (value.startsWith("rgb(") && value.endsWith(")")) {
            // If so, parse the color value as an RGB color value
            return parseRgbColor(value);
        }
        
        // Check if the color value is a named color value
        switch (value) {
            // If so, return the corresponding Color object
            case "blue":
                return Color.BLUE;
            case "red":
                return Color.RED;
            case "green":
                return Color.GREEN;
            case "black":
                return Color.BLACK;
            case "white":
                return Color.WHITE;
            default:
                // If the color value is not recognized, return Color.BLACK
                return Color.BLACK;
        }
    }

    /**
     * Parses a hexadecimal color value and returns a Color object for the parsed color.
     * <p>
     * This method handles both three-digit and six-digit hexadecimal color values.
     * If the input is a three-digit color value, it expands it to a six-digit value by
     * repeating each digit. For example, "#123" becomes "#112233".
     * <p>
     * Once the color value is expanded to six digits, it is parsed into an integer,
     * representing the RGB components. This integer is then used to create a Color object.
     * <p>
     * If the input is not a valid hexadecimal color string, the method will throw an exception.
     *
     * @param hex The hexadecimal color value to parse, specified as a string, starting with '#'.
     * @return A Color object representing the parsed color.
     */
    private static Color parseHexColor(String hex) {
        if (hex == null || !hex.startsWith("#")) {
            throw new IllegalArgumentException("Hex color must start with '#' and be non-null.");
        }

        // Remove the leading '#' character from the hex string
        hex = hex.substring(1); 
        
        // Check if the hex string is a shorthand three-digit format
        if (hex.length() == 3) {
            // Extract the individual red, green, and blue components as characters
            char r = hex.charAt(0);
            char g = hex.charAt(1);
            char b = hex.charAt(2);
            
            // Expand each component to a two-digit format by repeating the character
            hex = "" + r + r + g + g + b + b;
        }

        if (hex.length() == 4) {
            // Extract the individual red, green, and blue components as characters
            char r = hex.charAt(0);
            char g = hex.charAt(1);
            char b = hex.charAt(2);
            char a = hex.charAt(3);
            
            // Expand each component to a two-digit format by repeating the character
            // Note: In Java’s Color(int rgba, boolean hasAlpha) constructor, the bits are interpreted as
            // 0xAARRGGBB (alpha in the top 8 bits, then red, green, and blue).
            hex = "" + a + a + r + r + g + g + b + b;
        }
        
        if (hex.length() == 6) {
            // Parse the six-digit hex string as an integer (RGB only)
            int rgb = Integer.parseInt(hex, 16);
            return new Color(rgb);
        } else if (hex.length() == 8) {
            // Parse the eight-digit hex string as an unsigned integer (RGBA)
            // Using parseUnsignedInt to correctly handle values > Integer.MAX_VALUE
            // hex is RRGGBBAA
            int c = Integer.parseUnsignedInt(hex, 16);
            
            // Extract the bytes in RRGGBBAA order
            int r = (c >>> 24) & 0xFF;
            int g = (c >>> 16) & 0xFF;
            int b = (c >>>  8) & 0xFF;
            int a =  c         & 0xFF;

            // Reassemble into AARRGGBB for Java's Color constructor
            int argb = ((a & 0xFF) << 24)
                    | ((r & 0xFF) << 16)
                    | ((g & 0xFF) <<  8)
                    |  (b & 0xFF);
            return new Color(argb, true);
        } else {
            throw new IllegalArgumentException("Invalid hex color length: " + hex.length());
        }
    }

    /**
     * Parses an RGB color value string and returns a Color object for the parsed color.
     * <p>
     * The RGB color value is expected to be in the format "rgb(rrr,ggg,bbb)",
     * where "rrr", "ggg", and "bbb" are the red, green, and blue components,
     * respectively, specified as decimal numbers. If the input is not in the
     * expected format or contains fewer than three components, the method
     * returns Color.BLACK.
     * <p>
     * This method assumes that the input string is well-formed and does not
     * perform extensive validation beyond checking the number of components.
     * <p>
     * This method will extract the RGB components from the input string as
     * follows:
     * <ol>
     * <li>First, it will extract the inner string enclosed by parentheses from
     * the input string. For example, if the input string is "rgb(1,2,3)",
     * the inner string will be "1,2,3".</li>
     * <li>Next, it will split the inner string by the comma character and
     * store the split strings in an array. For example, if the inner string
     * is "1,2,3", the array will contain the strings "1", "2", and "3".</li>
     * <li>Finally, it will attempt to parse the first three strings in the
     * array as integers and create a Color object using the parsed integer
     * values. If the array contains fewer than three elements, the method
     * will return Color.BLACK.
     * </ol>
     *
     * @param rgbStr The RGB color value to parse, specified as a string.
     * @return A Color object representing the parsed color, or Color.BLACK if the input is invalid.
     */
    private static Color parseRgbColor(String rgbStr) {
        // Extract the inner string enclosed by parentheses from the input string
        String inner = rgbStr.substring(rgbStr.indexOf('(') + 1, rgbStr.lastIndexOf(')'));

        // Split the inner string by the comma character and store the split strings in an array
        String[] parts = inner.split(",");

        // Check if the array contains at least three elements
        if (parts.length < 3) return Color.BLACK;

        // Attempt to parse the first three strings in the array as integers
        int r = Integer.parseInt(parts[0].trim());
        int g = Integer.parseInt(parts[1].trim());
        int b = Integer.parseInt(parts[2].trim());

        // Create and return a new Color object using the parsed integer values
        return new Color(r, g, b);
    }
    
}
