package cocoismagik.fileops;

import java.util.regex.Pattern;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import cocoismagik.datastructures.AnimInstruction;

public class AnimFileUtils {

    private AnimFileUtils() {}
    // Regex for a valid polygon ID: letters, digits, underscores, or hyphens
    private static final Pattern ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");

    // Regex for an “add” or “multiply” instruction in edit: a<number> or m<number>
    private static final Pattern EDIT_INSTR_PATTERN = Pattern.compile("^[am]-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?$");

    /**
     * Validates the raw contents of an .svga animation file.
     * If valid, returns the same raw string. If invalid, throws IllegalArgumentException.
     */


    /**
     * Validates the raw contents of an .svga animation file.
     * If valid, returns the same raw string. If invalid, throws IllegalArgumentException.
     *
     * The file is expected to consist of a series of lines, each of which is a command in the animation.
     * Blank lines and lines starting with "#" are ignored.
     * Commands are of the form "target transform [args...]".
     * The target is an identifier for a polygon, and the transform is one of "translate", "scale", "rotate", "skewX", "skewY", "reset", or "edit".
     * The transform is followed by its arguments, which vary depending on the transform type.
     * The "edit" transform is special; it takes multiple lines, which are processed as a single instruction.
     */
    public static String validateAnimation(String content) throws IllegalArgumentException {
        if (content == null) {
            System.err.println("Animation content is null");
            throw new IllegalArgumentException("Animation content is null");
        }

        String[] rawLines = content.split("\n", -1);
        int lineCount = rawLines.length;
        int i = 0;

        while (i < lineCount) {
            String originalLine = rawLines[i];
            String line = originalLine.trim();

            // Skip blank lines and comments
            if (line.isEmpty() || line.startsWith("#")) {
                System.out.println("[Info] Skipping line " + (i+1) + ": " + originalLine);
                i++;
                continue;
            }

            // We have a non-blank, non-comment line; process it
            System.out.println("[Info] Processing line " + (i+1) + ": " + line);
            String[] tokens = line.split("\\s+", 3);
            if (tokens.length < 2) {
                System.err.println("[Error] Line " + (i+1) + " error: must have at least a target and a transform type");
                throw new IllegalArgumentException("[Error] Line " + (i+1) + ": must have at least a target and a transform type");
            }

            String target = tokens[0];
            validateTarget(target, i+1);

            String ttype = tokens[1];
            switch (ttype) {
                case "translate":
                    validateTranslate(tokens, i+1);
                    i++;
                    break;
                case "scale":
                    validateScale(tokens, i+1);
                    i++;
                    break;
                case "rotate":
                    validateRotate(tokens, i+1);
                    i++;
                    break;
                case "skewX":
                    validateSkewX(tokens, i+1);
                    i++;
                    break;
                case "skewY":
                    validateSkewY(tokens, i+1);
                    i++;
                    break;
                case "reset":
                    validateReset(tokens, i+1);
                    i++;
                    break;
                case "edit":
                    i = validateEdit(rawLines, i);
                    break;
                default:
                    System.err.println("Line " + (i+1) + " error: unknown transform type \"" + ttype + "\"");
                    throw new IllegalArgumentException("Line " + (i+1) + ": unknown transform type \"" + ttype + "\"");
            }
            System.out.println("[Info] Validated line " + (i+1) + ": " + line);
            i++;
        }

        System.out.println("[Info] Animation content validated successfully");
        return content;
    }

    public static List<Map<String, AnimInstruction>> animationInstructionsFromRawContent(String rawContent) {
        List<Map<String, AnimInstruction>> instructions = new ArrayList<>();
        String[] lines = rawContent.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.startsWith("#")) {
                continue;  // comment
            }
            if (line.isEmpty()) {
                continue;  // blank line
            }
            // The string field is the key, and the AnimInstruction is the value which can be created by just feeding the
            // constructor the line
            Map<String, AnimInstruction> instruction = new HashMap<>();
            instruction.put(line.split("\\s+")[0], new AnimInstruction(line));
            instructions.add(instruction);
        }
        return instructions;
    }

    /** Validates that the target is either "all" or matches the ID pattern. */
    private static void validateTarget(String target, int lineNum) {
        if ("all".equals(target)) {
            return;
        }
        if (!ID_PATTERN.matcher(target).matches()) {
            throw new IllegalArgumentException("Line " + lineNum + ": invalid target \"" + target +
                                               "\". Must be \"all\" or match [A-Za-z0-9_-]+");
        }
        // Note: We cannot check existence against base_image.svg here, so we only verify syntax.
    }

    /** Validates translate <dx> <dy> (2 parameters). */
    private static void validateTranslate(String[] tokens, int lineNum) {
        if (tokens.length != 3) {
            throw new IllegalArgumentException("Line " + lineNum + ": translate requires exactly 2 parameters");
        }
        String[] params = tokens[2].split("\\s+");
        if (params.length != 2) {
            throw new IllegalArgumentException("Line " + lineNum + ": translate requires exactly 2 parameters");
        }
        parseFloat(params[0], "Line " + lineNum + ": translate dx is not a valid number");
        parseFloat(params[1], "Line " + lineNum + ": translate dy is not a valid number");
    }

    /** Validates scale <sx> <sy> (2 parameters). */
    private static void validateScale(String[] tokens, int lineNum) {
        if (tokens.length != 3) {
            throw new IllegalArgumentException("Line " + lineNum + ": scale requires exactly 2 parameters");
        }
        String[] params = tokens[2].split("\\s+");
        if (params.length != 2) {
            throw new IllegalArgumentException("Line " + lineNum + ": scale requires exactly 2 parameters");
        }
        parseFloat(params[0], "Line " + lineNum + ": scale sx is not a valid number");
        parseFloat(params[1], "Line " + lineNum + ": scale sy is not a valid number");
    }

    /** Validates rotate <θ> <cx> <cy> (3 parameters, θ integer 0–359). */
    private static void validateRotate(String[] tokens, int lineNum) {
        if (tokens.length != 3) {
            throw new IllegalArgumentException("Line " + lineNum + ": rotate requires exactly 3 parameters");
        }
        String[] params = tokens[2].split("\\s+");
        if (params.length != 3) {
            throw new IllegalArgumentException("Line " + lineNum + ": rotate requires exactly 3 parameters");
        }
        int theta = parseInt(params[0], "Line " + lineNum + ": rotate angle is not a valid integer");
        if (theta < 0 || theta > 359) {
            throw new IllegalArgumentException("Line " + lineNum + ": rotate angle must be between 0 and 359, found " + theta);
        }
        parseFloat(params[1], "Line " + lineNum + ": rotate cx is not a valid number");
        parseFloat(params[2], "Line " + lineNum + ": rotate cy is not a valid number");
    }

    /** Validates skewX <α> (1 parameter). */
    private static void validateSkewX(String[] tokens, int lineNum) {
        if (tokens.length != 3) {
            throw new IllegalArgumentException("Line " + lineNum + ": skewX requires exactly 1 parameter");
        }
        String param = tokens[2].trim();
        parseFloat(param, "Line " + lineNum + ": skewX angle is not a valid number");
    }

    /** Validates skewY <β> (1 parameter). */
    private static void validateSkewY(String[] tokens, int lineNum) {
        if (tokens.length != 3) {
            throw new IllegalArgumentException("Line " + lineNum + ": skewY requires exactly 1 parameter");
        }
        String param = tokens[2].trim();
        parseFloat(param, "Line " + lineNum + ": skewY angle is not a valid number");
    }

    /** Validates reset (no parameters). */
    private static void validateReset(String[] tokens, int lineNum) {
        if (tokens.length != 2) {
            throw new IllegalArgumentException("Line " + lineNum + ": reset takes no parameters");
        }
    }

    /**
     * Validates an edit block, which may span multiple lines.
     * Returns the index of the next line to process (i.e., one past the closing '>').
     */
    private static int validateEdit(String[] rawLines, int startIdx) {
        int lineCount = rawLines.length;
        String firstLine = rawLines[startIdx].trim();
        // Must have at least three tokens: target, "edit", and a token that begins with '<'
        String[] initialTokens = firstLine.split("\\s+", 3);
        if (initialTokens.length < 3) {
            throw new IllegalArgumentException("Line " + (startIdx+1) + ": edit must be followed by a '<...>' block");
        }
        String remainder = firstLine.substring(firstLine.indexOf('<')).trim();
        if (!remainder.startsWith("<")) {
            throw new IllegalArgumentException("Line " + (startIdx+1) + ": edit block must start with '<'");
        }

        StringBuilder sb = new StringBuilder();
        sb.append(remainder);

        int endLineIdx = startIdx;
        // If this line ends with '>', we have the entire block
        if (!remainder.endsWith(">")) {
            // Accumulate subsequent lines until we find a line ending with '>'
            boolean foundClosing = false;
            while (endLineIdx + 1 < lineCount) {
                endLineIdx++;
                String line = rawLines[endLineIdx].trim();
                // Even if it's blank or a comment, treat as part of the edit block until '>' found
                sb.append(" ").append(line);
                if (line.endsWith(">")) {
                    foundClosing = true;
                    break;
                }
            }
            if (!foundClosing) {
                throw new IllegalArgumentException("Edit block starting at line " + (startIdx+1) + " is missing a closing '>'");
            }
        }

        // Now sb.toString() contains something like "< e,e e,e a1,a1 >" possibly with internal newlines/spaces
        String blockText = sb.toString().trim();
        if (!blockText.startsWith("<") || !blockText.endsWith(">")) {
            throw new IllegalArgumentException("Edit block must start with '<' and end with '>'");
        }
        String inner = blockText.substring(1, blockText.length() - 1).trim();  // strip angle brackets

        if (inner.isEmpty()) {
            throw new IllegalArgumentException("Edit block cannot be empty");
        }

        // Split inner by whitespace to get “instrX,instrY” pairs
        String[] instrPairs = inner.split("\\s+");
        // We cannot know the number of base points here, so only check format: each pair must be XInstr,YInstr
        for (String pair : instrPairs) {
            String[] comps = pair.split(",", 2);
            if (comps.length != 2) {
                throw new IllegalArgumentException("Invalid edit instruction \"" + pair +
                        "\"; must be in the form instrX,instrY");
            }
            validateEditInstruction(comps[0], startIdx + 1);
            validateEditInstruction(comps[1], startIdx + 1);
        }
        // We allow fewer pairs than number of base points; the loader will assume trailing e,e

        // Return the line after the one containing '>'
        return endLineIdx + 1;
    }

    /** Validates a single edit instruction, e.g. "e", "a1.5", "m0.5". */
    private static void validateEditInstruction(String instr, int lineNum) {
        if ("e".equals(instr)) {
            return;
        }
        Matcher m = EDIT_INSTR_PATTERN.matcher(instr);
        if (!m.matches()) {
            throw new IllegalArgumentException("Line " + lineNum + ": invalid edit instruction \"" + instr +
                                               "\". Must be 'e', 'a<real>', or 'm<real>'");
        }
        // Further parse the number after a or m to ensure valid float
        String numberPart = instr.substring(1);
        parseFloat(numberPart, "Line " + lineNum + ": invalid number in edit instruction \"" + instr + "\"");
    }

    /** Attempts to parse a string as a float; throws IllegalArgumentException with message if it fails. */
    private static void parseFloat(String s, String errMsg) {
        try {
            Float.parseFloat(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(errMsg);
        }
    }

    /** Attempts to parse a string as an integer; throws IllegalArgumentException with message if it fails. */
    private static int parseInt(String s, String errMsg) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(errMsg);
        }
    }

    
}
