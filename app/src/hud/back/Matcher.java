package hud.back;

/** Finds an icon shape in a screen region, light-on-dark or dark-on-light. */
final class Matcher {
    private static final int MIN_CONTRAST = 110;
    private static final double MAX_WRONG = 0.20; // share of the icon's own pixel count

    /** Returns the centre {x, y} of the best match with its top-left in the region, or null. */
    static int[] find(int[] lum, int width, int height, String[] glyph,
                      int left, int top, int right, int bottom) {
        int gh = glyph.length, gw = glyph[0].length();
        int ink = 0;
        for (String row : glyph) for (int i = 0; i < gw; i++) if (row.charAt(i) == '#') ink++;
        int best = (int) (ink * MAX_WRONG) + 1;
        int[] hit = null;
        for (int y = top; y <= Math.min(bottom, height - gh); y++) {
            for (int x = left; x <= Math.min(right, width - gw); x++) {
                int bg = lum[y * width + x];
                // The glyph's margin is blank: cheap reject on the other three corners.
                if (Math.abs(lum[y * width + x + gw - 1] - bg) > 30
                        || Math.abs(lum[(y + gh - 1) * width + x] - bg) > 30
                        || Math.abs(lum[(y + gh - 1) * width + x + gw - 1] - bg) > 30) continue;
                int wrong = 0;
                for (int j = 0; j < gh && wrong < best; j++) {
                    String row = glyph[j];
                    for (int i = 0; i < gw; i++) {
                        boolean on = Math.abs(lum[(y + j) * width + x + i] - bg) > MIN_CONTRAST;
                        if (on != (row.charAt(i) == '#')) wrong++;
                    }
                }
                if (wrong < best) {
                    best = wrong;
                    hit = new int[] {x + gw / 2, y + gh / 2};
                }
            }
        }
        return hit;
    }
}
