package hu.malaclord.shire.client.util;

public class OklchColor {

    /* =======================
       Public API
       ======================= */

    // rgb: [0..255, 0..255, 0..255]
    // returns {L, C, H} where L ∈ [0,1], C ≥ 0, H in degrees [0,360)
    public static double[] rgbToOklch(int r, int g, int b) {
        // sRGB → linear RGB
        double rl = srgbToLinear(r / 255.0);
        double gl = srgbToLinear(g / 255.0);
        double bl = srgbToLinear(b / 255.0);

        // linear RGB → OKLab
        double l = 0.4122214708 * rl + 0.5363325363 * gl + 0.0514459929 * bl;
        double m = 0.2119034982 * rl + 0.6806995451 * gl + 0.1073969566 * bl;
        double s = 0.0883024619 * rl + 0.2817188376 * gl + 0.6299787005 * bl;

        l = Math.cbrt(l);
        m = Math.cbrt(m);
        s = Math.cbrt(s);

        double L = 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s;
        double a = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s;
        double b2 = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s;

        // OKLab → OKLCH
        double C = Math.sqrt(a * a + b2 * b2);
        double H = Math.toDegrees(Math.atan2(b2, a));
        if (H < 0) H += 360;

        return new double[]{L, C, H};
    }

    // L ∈ [0,1], C ≥ 0, H in degrees
    // returns rgb int array [0..255]
    public static int[] oklchToRgb(double L, double C, double H) {
        double hRad = Math.toRadians(H);

        // OKLCH → OKLab
        double a = C * Math.cos(hRad);
        double b = C * Math.sin(hRad);

        // OKLab → linear RGB
        double l = L + 0.3963377774 * a + 0.2158037573 * b;
        double m = L - 0.1055613458 * a - 0.0638541728 * b;
        double s = L - 0.0894841775 * a - 1.2914855480 * b;

        l = l * l * l;
        m = m * m * m;
        s = s * s * s;

        double rl = +4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s;
        double gl = -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s;
        double bl = -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s;

        // linear RGB → sRGB
        int r = to8Bit(linearToSrgb(rl));
        int g = to8Bit(linearToSrgb(gl));
        int bOut = to8Bit(linearToSrgb(bl));

        return new int[]{r, g, bOut};
    }

    /* =======================
       Helpers
       ======================= */

    private static double srgbToLinear(double c) {
        if (c <= 0.04045) {
            return c / 12.92;
        }
        return Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double linearToSrgb(double c) {
        if (c <= 0.0031308) {
            return 12.92 * c;
        }
        return 1.055 * Math.pow(c, 1.0 / 2.4) - 0.055;
    }

    private static int to8Bit(double v) {
        return (int) Math.round(
                Math.max(0, Math.min(1, v)) * 255
        );
    }
}