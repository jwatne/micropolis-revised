package micropolisj.utilities;

import static micropolisj.engine.TileConstants.*;
import static micropolisj.engine.TileConstants.industrialZonePop;

import micropolisj.engine.Micropolis;

/** Utility for performing population density scans. */
public class PopulationDensityScanner {
  public static void calculateCenterMass(final Micropolis micropolis) {
    popDenScan(micropolis);
  }

  public static void popDenScan(final Micropolis micropolis) {
    int xtot = 0;
    int ytot = 0;
    int zoneCount = 0;
    int width = micropolis.getWidth();
    int height = micropolis.getHeight();
    int[][] tem = new int[(height + 1) / 2][(width + 1) / 2];

    for (int x = 0; x < width; x++) {
      for (int y = 0; y < height; y++) {
        char tile = micropolis.getTile(x, y);

        if (isZoneCenter(tile)) {
          int den = computePopDen(micropolis, x, y, tile) * 8;
          if (den > 254) den = 254;
          tem[y / 2][x / 2] = den;
          xtot += x;
          ytot += y;
          zoneCount++;
        }
      }
    }

    tem = Micropolis.doSmooth(tem);
    tem = Micropolis.doSmooth(tem);
    tem = Micropolis.doSmooth(tem);

    for (int x = 0; x < (width + 1) / 2; x++) {
      for (int y = 0; y < (height + 1) / 2; y++) {
        micropolis.getPopDensity()[y][x] = 2 * tem[y][x];
      }
    }

    distIntMarket(micropolis); // set ComRate

    // find center of mass for city
    if (zoneCount == 0) {
      micropolis.setCenterMassX((width + 1) / 2);
      micropolis.setCenterMassY((height + 1) / 2);
    } else {
      micropolis.setCenterMassX(xtot / zoneCount);
      micropolis.setCenterMassY(ytot / zoneCount);
    }

    micropolis.fireMapOverlayDataChanged(); // PDMAP
    micropolis.fireMapOverlayDataChanged(); // RGMAP
  }

  private static int computePopDen(
      final Micropolis micropolis, final int x, final int y, final char tile) {
    if (tile == RESCLR) return micropolis.doFreePop(x, y);

    if (tile < COMBASE) return residentialZonePop(tile);

    if (tile < INDBASE) return commercialZonePop(tile) * 8;

    if (tile < PORTBASE) return industrialZonePop(tile) * 8;

    return 0;
  }

  private static void distIntMarket(final Micropolis micropolis) {
    final int[][] comRate = micropolis.getComRate();

    for (int y = 0; y < comRate.length; y++) {
      for (int x = 0; x < comRate[y].length; x++) {
        int z = micropolis.getDisCC(x * 4, y * 4);
        z /= 4;
        z = 64 - z;
        comRate[y][x] = z;
      }
    }
  }
}
