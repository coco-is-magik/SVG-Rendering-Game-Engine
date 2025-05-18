package cocoismagik.maps;

public class HexGridSpace {

    public enum Orientation {
        POINTY_TOP, //vertex up
        FLAT_TOP // edge up
    }

    private final Orientation orientation;
    private final double hexSize;
    private final double prismHeight;

    public HexGridSpace(Orientation orientation, double hexSize, double prismHeight) {
        this.orientation = orientation;
        this.hexSize = hexSize;
        this.prismHeight = prismHeight;
    }

    public double[] toWorld(double q, double r, double h) {
        double x, y, z;

        if (orientation == Orientation.POINTY_TOP) {
            x = hexSize * 3.0 / 2.0 * q;
            y = hexSize * Math.sqrt(3) * (r + q / 2.0);
        } else { // FLAT_TOP
            x = hexSize * Math.sqrt(3) * (q + r / 2.0);
            y = hexSize * 3.0 / 2.0 * r;
        }

        z = h * prismHeight;

        return new double[] { x, y, z };
    }
}
