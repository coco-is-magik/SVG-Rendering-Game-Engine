package cocoismagik.maps;

public class FlexibleMapProjection {

    private double angleXY = 0; // in radians
    private double angleXZ = 0; // in radians

    private double screenScale = 1.0;
    private double offsetX = 0.0;
    private double offsetY = 0.0;

    /**
     * Updates the projection angles based on object and camera positions.
     */
    public void lookAt(double objectX, double objectY, double objectZ,
                       double cameraX, double cameraY, double cameraZ) {
        double dx = objectX - cameraX;
        double dy = objectY - cameraY;
        double dz = objectZ - cameraZ;

        // Compute angles in XY and XZ planes
        this.angleXY = Math.atan2(dy, dx); // azimuth
        this.angleXZ = Math.atan2(dz, dx); // elevation (could also be dz / dy)
    }

    public void setScreenScale(double scale) {
        this.screenScale = scale;
    }

    public void setOffset(double offsetX, double offsetY) {
        this.offsetX = offsetX;
        this.offsetY = offsetY;
    }

    public double getAngleXYDegrees() {
        double degrees = Math.toDegrees(angleXY);
        return (degrees < 0) ? degrees + 360 : degrees;
    }

    public double getAngleXZDegrees() {
        double degrees = Math.toDegrees(angleXZ);
        return (degrees < 0) ? degrees + 360 : degrees;
    }

    /**
     * Projects a 3D world coordinate (x, y, z) onto 2D screen space.
     */
    public Point project(double x, double y, double z) {
        // Screen X axis (right)
        double sx = -Math.sin(angleXY);
        double sy = Math.cos(angleXY);
        double sz = 0;

        // Screen Y axis (up)
        double ux = -Math.cos(angleXY) * Math.sin(angleXZ);
        double uy = -Math.sin(angleXY) * Math.sin(angleXZ);
        double uz = Math.cos(angleXZ);

        // Project to screen space
        double screenX = (x * sx + y * sy + z * sz) * screenScale + offsetX;
        double screenY = (x * ux + y * uy + z * uz) * screenScale + offsetY;

        return new Point(screenX, screenY);
    }

    public static class Point {
        public final double x;
        public final double y;

        public Point(double x, double y) {
            this.x = x;
            this.y = y;
        }

        @Override
        public String toString() {
            return "(" + x + ", " + y + ")";
        }
    }
}


