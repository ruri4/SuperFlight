package one.ruri.superflight.client.render.remote;

final class RemotePoseHistory {
    static final int POSE_HISTORY = 8;
    final long[] poseMs = new long[8];
    final double[] poseX = new double[8];
    final double[] poseY = new double[8];
    final double[] poseZ = new double[8];
    int poseHead;
    int poseCount;

    void pushPose(double x, double y, double z, long nowMs) {
        this.poseMs[this.poseHead] = nowMs;
        this.poseX[this.poseHead] = x;
        this.poseY[this.poseHead] = y;
        this.poseZ[this.poseHead] = z;
        this.poseHead = (this.poseHead + 1) % 8;
        if (this.poseCount < 8) {
            this.poseCount++;
        }
    }

    double[] poseAt(double timeMs) {
        if (this.poseCount <= 0) {
            return null;
        }

        int newest = (this.poseHead - 1 + 8) % 8;
        int oldest = (this.poseHead - this.poseCount + 8) % 8;
        if (this.poseCount == 1 || timeMs >= this.poseMs[newest]) {
            return new double[] {this.poseX[newest], this.poseY[newest], this.poseZ[newest]};
        }

        if (timeMs <= this.poseMs[oldest]) {
            return new double[] {this.poseX[oldest], this.poseY[oldest], this.poseZ[oldest]};
        }

        int segment = 0;

        for (int k = 0; k < this.poseCount - 1; k++) {
            int a = (this.poseHead - this.poseCount + k + 8) % 8;
            int b = (a + 1) % 8;
            if (this.poseMs[a] <= timeMs && timeMs <= this.poseMs[b]) {
                segment = k;
                break;
            }
        }

        int k1 = segment;
        int k2 = segment + 1;
        int k0 = Math.max(0, k1 - 1);
        int k3 = Math.min(this.poseCount - 1, k2 + 1);
        double t0 = this.chronoMs(k0);
        double t1 = this.chronoMs(k1);
        double t2 = this.chronoMs(k2);
        double t3 = this.chronoMs(k3);
        double span = t2 - t1;
        if (span <= 0.0) {
            return new double[] {this.chronoX(k1), this.chronoY(k1), this.chronoZ(k1)};
        }

        double u = (timeMs - t1) / span;
        if (u < 0.0) {
            u = 0.0;
        } else if (u > 1.0) {
            u = 1.0;
        }

        double u2 = u * u;
        double u3 = u2 * u;
        double h00 = 2.0 * u3 - 3.0 * u2 + 1.0;
        double h10 = u3 - 2.0 * u2 + u;
        double h01 = -2.0 * u3 + 3.0 * u2;
        double h11 = u3 - u2;
        double g0 = t2 - t0;
        double g1 = t3 - t1;
        return new double[] {
            this.hermite(
                    this.chronoX(k0),
                    this.chronoX(k1),
                    this.chronoX(k2),
                    this.chronoX(k3),
                    g0,
                    g1,
                    span,
                    h00,
                    h10,
                    h01,
                    h11),
            this.hermite(
                    this.chronoY(k0),
                    this.chronoY(k1),
                    this.chronoY(k2),
                    this.chronoY(k3),
                    g0,
                    g1,
                    span,
                    h00,
                    h10,
                    h01,
                    h11),
            this.hermite(
                    this.chronoZ(k0),
                    this.chronoZ(k1),
                    this.chronoZ(k2),
                    this.chronoZ(k3),
                    g0,
                    g1,
                    span,
                    h00,
                    h10,
                    h01,
                    h11)
        };
    }

    private double hermite(
            double p0,
            double p1,
            double p2,
            double p3,
            double g0,
            double g1,
            double span,
            double h00,
            double h10,
            double h01,
            double h11) {
        double m1 = g0 > 1.0E-6 ? (p2 - p0) / g0 * span : p2 - p1;
        double m2 = g1 > 1.0E-6 ? (p3 - p1) / g1 * span : p2 - p1;
        return h00 * p1 + h10 * m1 + h01 * p2 + h11 * m2;
    }

    private int chronoIndex(int k) {
        return (this.poseHead - this.poseCount + k + 8) % 8;
    }

    private double chronoMs(int k) {
        return this.poseMs[this.chronoIndex(k)];
    }

    private double chronoX(int k) {
        return this.poseX[this.chronoIndex(k)];
    }

    private double chronoY(int k) {
        return this.poseY[this.chronoIndex(k)];
    }

    private double chronoZ(int k) {
        return this.poseZ[this.chronoIndex(k)];
    }
}
