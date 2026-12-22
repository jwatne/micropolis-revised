package micropolisj.utilities;

import static micropolisj.engine.TileConstants.*;

import java.util.Arrays;
import java.util.Stack;
import micropolisj.engine.CityLocation;
import micropolisj.engine.Micropolis;
import micropolisj.engine.MicropolisMessage;

/** Utility for scanning power usage by Micropolis instance. */
public class PowerScanner {
  public static void powerScan(final Micropolis micropolis) {
    // clear powerMap
    final boolean[][] powerMap = micropolis.getPowerMap();

    for (boolean[] bb : powerMap) {
      Arrays.fill(bb, false);
    }

    //
    // Note: brownouts are based on total number of power plants, not the number
    // of power plants connected to your city.
    //
    int maxPower = micropolis.getCoalCount() * 700 + micropolis.getNuclearCount() * 2000;
    int numPower = 0;
    // This is kind of odd algorithm, but I haven't the heart to rewrite it at
    // this time.
    final Stack<CityLocation> powerPlants = micropolis.getPowerPlants();

    while (!powerPlants.isEmpty()) {
      CityLocation loc = powerPlants.pop();
      int aDir = 4;
      int conNum;

      do {
        if (++numPower > maxPower) {
          // trigger notification
          MessageUtilities.sendMessage(MicropolisMessage.BROWNOUTS_REPORT, micropolis);
          return;
        }

        movePowerLocation(micropolis, loc, aDir);
        powerMap[loc.getY()][loc.getX()] = true;
        conNum = 0;
        int dir = 0;

        while (dir < 4 && conNum < 2) {
          if (testForCond(micropolis, loc, dir)) {
            conNum++;
            aDir = dir;
          }

          dir++;
        }

        if (conNum > 1) {
          powerPlants.add(new CityLocation(loc.getX(), loc.getY()));
        }
      } while (conNum != 0);
    }
  }

  private static boolean testForCond(
      final Micropolis micropolis, final CityLocation loc, final int dir) {
    int xsave = loc.getX();
    int ysave = loc.getY();
    boolean rv = false;

    if (movePowerLocation(micropolis, loc, dir)) {
      char t = micropolis.getTile(loc.getX(), loc.getY());
      rv =
          isConductive(t)
              && t != NUCLEAR
              && t != POWERPLANT
              && !micropolis.hasPower(loc.getX(), loc.getY());
    }

    loc.setX(xsave);
    loc.setY(ysave);
    return rv;
  }

  public static boolean movePowerLocation(
      final Micropolis micropolis, final CityLocation loc, final int dir) {
    switch (dir) {
      case 0:
        if (loc.getY() > 0) {
          loc.setY(loc.getY() - 1);
          return true;
        } else return false;
      case 1:
        if (loc.getX() + 1 < micropolis.getWidth()) {
          loc.setX(loc.getX() + 1);
          return true;
        } else return false;
      case 2:
        if (loc.getY() + 1 < micropolis.getHeight()) {
          loc.setY(loc.getY() + 1);
          return true;
        } else return false;
      case 3:
        if (loc.getX() > 0) {
          loc.setX(loc.getX() - 1);
          return true;
        } else return false;
      case 4:
        return true;
    }

    return false;
  }
}
