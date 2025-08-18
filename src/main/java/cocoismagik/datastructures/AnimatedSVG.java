package cocoismagik.datastructures;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import cocoismagik.fileops.AnimFileUtils;

public class AnimatedSVG {

    private final String rawContent;
    private final Map<Integer, List<Map<String, AnimInstruction>>> instructionsByFrame;

    public AnimatedSVG(String path) throws IOException, IllegalArgumentException {
        FileHandle svgFile = Gdx.files.internal(path);
        // Read the SVG file content into a string
        this.rawContent = svgFile.readString();
        System.out.println("[Info] Validating animation: " + path);
        AnimFileUtils.validateAnimation(this.rawContent);
        this.instructionsByFrame = buildInstructionsPerFrame(this.rawContent);
    }

    private Map<Integer, List<Map<String, AnimInstruction>>> buildInstructionsPerFrame(String rawContent) {
        // Iterate over raw content, separate blocks by blank lines separating frames
        List<String> blocks = splitIntoFrameBlocks(rawContent);
        //Setup map
        Map<Integer, List<Map<String, AnimInstruction>>> returnMap = new HashMap<>();

        for(int i = 0; i < blocks.size(); i++){
            String block = blocks.get(i);
            List<Map<String, AnimInstruction>> instructions = AnimFileUtils.animationInstructionsFromRawContent(block);
            returnMap.put(i+1, instructions);
        }
        return returnMap;
    }

    private List<String> splitIntoFrameBlocks(String rawContent) {
        List<String> blocks = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        String[] lines = rawContent.split("\\r?\\n");
        for (String raw : lines) {
            String line = raw.trim();

            // 1) Skip full‐line comments
            if (line.startsWith("#")) {
                continue;
            }

            // 2) Blank line → end of current block (if non‐empty)
            if (line.isEmpty()) {
                if (current.length() > 0) {
                    blocks.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }

            // 3) Real instruction line → append (with newline if needed)
            if (current.length() > 0) {
                current.append("\n");
            }
            current.append(line);
        }

        // 4) Final block (if content didn’t end with a blank line)
        if (current.length() > 0) {
            blocks.add(current.toString());
        }

        return blocks;
    }

    public String getRawContent() {
        return rawContent;
    }

    public Map<Integer, List<Map<String, AnimInstruction>>> getInstructionsByFrame() {
        return instructionsByFrame;
    }

    public List<Map<String, AnimInstruction>> getInstructionsForFrame(int frame) {
        return instructionsByFrame.getOrDefault(frame, new ArrayList<>());
    }

    public int getFrameCount() {
        return instructionsByFrame.size();
    }
    
}
