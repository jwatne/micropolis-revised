package micropolisj.utilities;

import static micropolisj.engine.TileConstants.*;
import static micropolisj.engine.TileConstants.LOMASK;

import java.io.*;
import micropolisj.engine.CityEval;
import micropolisj.engine.History;
import micropolisj.engine.Micropolis;
import micropolisj.engine.ToolEffect;

/** Utility for saving a Micropolis city instance to disk. */
public class CitySaver {

  public static final int SIXTY_FIVE_K = 65536;

  public static void save(final Micropolis micropolis, final File filename) throws IOException {
    save(micropolis, new FileOutputStream(filename));
  }

  private static void save(final Micropolis micropolis, final OutputStream outStream)
      throws IOException {
    final DataOutputStream out = new DataOutputStream(outStream);
    final History history = micropolis.getHistory();
    writeHistoryArray(history.getRes(), out);
    writeHistoryArray(history.getCom(), out);
    writeHistoryArray(history.getInd(), out);
    writeHistoryArray(history.getCrime(), out);
    writeHistoryArray(history.getPollution(), out);
    writeHistoryArray(history.getMoney(), out);
    writeMisc(micropolis, out);
    writeMap(micropolis, out);
    out.close();
  }

  private static void writeHistoryArray(final int[] array, final DataOutput out)
      throws IOException {
    for (int i = 0; i < 240; i++) {
      out.writeShort(array[i]);
    }
  }

  private static void writeMisc(final Micropolis micropolis, final DataOutput out)
      throws IOException {
    out.writeShort(0);
    out.writeShort(0);
    writeComResIndPopAndValues(micropolis, out);
    // 8
    out.writeInt(micropolis.getCityTime());
    out.writeShort(micropolis.getCrimeRamp());
    out.writeShort(micropolis.getPolluteRamp());
    // 12
    writeAverages(micropolis, out);
    out.writeShort(micropolis.getGameLevel());
    // 16
    writeEvaluationValues(micropolis, out);
    // 18

    for (int i = 18; i < 50; i++) {
      out.writeShort(0);
    }

    // 50
    out.writeInt(micropolis.getBudget().getTotalFunds());
    out.writeShort(micropolis.isAutoBulldoze() ? 1 : 0);
    out.writeShort(micropolis.isAutoBudget() ? 1 : 0);
    // 54
    out.writeShort(micropolis.isAutoGo() ? 1 : 0);
    out.writeShort(1); // userSoundOn
    out.writeShort(micropolis.getCityTax());
    out.writeShort(micropolis.getSimSpeed().ordinal());

    // 58
    writePercentages(micropolis, out);

    // 64
    for (int i = 64; i < 120; i++) {
      out.writeShort(0);
    }
  }

  private static void writeComResIndPopAndValues(Micropolis micropolis, DataOutput out)
      throws IOException {
    out.writeShort(micropolis.getResPop());
    out.writeShort(micropolis.getComPop());
    out.writeShort(micropolis.getIndPop());
    out.writeShort(micropolis.getResValue());
    out.writeShort(micropolis.getComValue());
    out.writeShort(micropolis.getIndValue());
  }

  private static void writeAverages(Micropolis micropolis, DataOutput out) throws IOException {
    out.writeShort(micropolis.getLandValueAverage());
    out.writeShort(micropolis.getCrimeAverage());
    out.writeShort(micropolis.getPollutionAverage());
  }

  private static void writeEvaluationValues(Micropolis micropolis, DataOutput out)
      throws IOException {
    final CityEval evaluation = micropolis.getEvaluation();
    out.writeShort(evaluation.getCityClass());
    out.writeShort(evaluation.getCityScore());
  }

  private static void writePercentages(Micropolis micropolis, DataOutput out) throws IOException {
    out.writeInt((int) (micropolis.getPolicePercent() * SIXTY_FIVE_K));
    out.writeInt((int) (micropolis.getFirePercent() * SIXTY_FIVE_K));
    out.writeInt((int) (micropolis.getRoadPercent() * SIXTY_FIVE_K));
  }

  private static void writeMap(final Micropolis micropolis, final DataOutput out)
      throws IOException {
    for (int x = 0; x < Micropolis.DEFAULT_WIDTH; x++) {
      for (int y = 0; y < Micropolis.DEFAULT_HEIGHT; y++) {
        int z = micropolis.getMap()[y][x];

        if (isConductive(z & LOMASK)) {
          z |= 16384; // synthesize CONDBIT on export
        }

        if (isCombustible(z & LOMASK)) {
          z |= 8192; // synthesize BURNBIT on export
        }

        if (isTileDozeable(micropolis, x, y)) {
          z |= 4096; // synthesize BULLBIT on export
        }

        if (isAnimated(z & LOMASK)) {
          z |= 2048; // synthesize ANIMBIT on export
        }

        if (isZoneCenter(z & LOMASK)) {
          z |= 1024; // synthesize ZONEBIT
        }

        out.writeShort(z);
      }
    }
  }

  private static boolean isTileDozeable(
      final Micropolis micropolis, final int xpos, final int ypos) {
    return Micropolis.isTileDozeable(new ToolEffect(micropolis, xpos, ypos));
  }
}
