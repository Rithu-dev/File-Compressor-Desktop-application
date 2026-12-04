package com.filetools.compress;

import java.io.File;
import java.io.IOException;

/** Finds the best-quality settings whose output fits under a target size (binary search). */
public final class TargetSizeSearch {
    private TargetSizeSearch() { }

    public record Result(byte[] data, Settings settings, boolean reached, boolean alreadyBelow) { }

    public static Result find(FileCompressor c, File file, long targetBytes) throws IOException {
        // 1) smallest we can possibly make
        Settings minS = Settings.ofLevel(0);
        byte[] minData = c.compress(file, minS);
        if (minData.length > targetBytes) return new Result(minData, minS, false, false);

        // 2) maybe even the best quality already fits
        Settings maxS = Settings.ofLevel(1);
        byte[] maxData = c.compress(file, maxS);
        if (maxData.length <= targetBytes) return new Result(maxData, maxS, true, true);

        // 3) binary search the level in between
        double lo = 0, hi = 1;
        byte[] best = minData;
        Settings bestS = minS;
        for (int i = 0; i < 9; i++) {
            double mid = (lo + hi) / 2;
            Settings s = Settings.ofLevel(mid);
            byte[] d = c.compress(file, s);
            if (d.length <= targetBytes) {
                lo = mid;
                best = d;
                bestS = s;
            } else {
                hi = mid;
            }
        }
        return new Result(best, bestS, true, false);
    }
}
