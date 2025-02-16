package cocoismagik.datastructures;

import java.awt.geom.Rectangle2D;

public class SimpleBoundingBox {
    public float xMin, yMin, xMax, yMax;

    public SimpleBoundingBox(float xMin, float yMin, float xMax, float yMax) {
        this.xMin = xMin;
        this.yMin = yMin;
        this.xMax = xMax;
        this.yMax = yMax;
    }

    public SimpleBoundingBox(Rectangle2D bounds) {
        this.xMin = (float) bounds.getMinX();
        this.yMin = (float) bounds.getMinY();
        this.xMax = (float) bounds.getMaxX();
        this.yMax = (float) bounds.getMaxY();
    }

    public SimpleBoundingBox(float[] coords) throws IllegalArgumentException {
        if (coords == null || coords.length < 2) {
            // Not enough data to form a bounding box
            throw new IllegalArgumentException("Not enough data to form a bounding box");
        }
        // Initialize min/max to the first coordinate
        float minX = coords[0];
        float maxX = coords[0];
        float minY = coords[1];
        float maxY = coords[1];
    
        // Iterate over x,y pairs
        for (int i = 2; i < coords.length; i += 2) {
            float x = coords[i];
            float y = coords[i+1];
            if (x < minX) minX = x;
            if (x > maxX) maxX = x;
            if (y < minY) minY = y;
            if (y > maxY) maxY = y;
        }

        this.xMin = minX;
        this.yMin = minY;
        this.xMax = maxX;
        this.yMax = maxY;
    }

    public boolean contains(SimpleBoundingBox other) {
        if(other == null) return false;
        return xMin <= other.xMin && xMax >= other.xMax && yMin <= other.yMin && yMax >= other.yMax;
    }
}
