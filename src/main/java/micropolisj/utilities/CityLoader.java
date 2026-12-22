package micropolisj.utilities;

import java.io.*;
import java.util.List;
import micropolisj.engine.*;

/** Loads Micropolis from a saved file. */
public class CityLoader {

  public static final double DOUBLE_64K = 65536.0;

  /**
   * Returns a Micropolis instance read from a file.
   *
   * @param file the input file.
   * @return a Micropolis instance read from the input file.
   * @throws IOException if an I/O error occurs.
   */
  public static Micropolis loadCityFromFile(File file) throws IOException {
    final Micropolis micropolis = new Micropolis();

    try (FileInputStream fis = new FileInputStream(file);
        DataInputStream dis = new DataInputStream(fis)) {
      if (fis.getChannel().size() > 27120) {
        // some editions of the classic Simcity game
        // start the file off with a 128-byte header,
        // but otherwise use the same format as us,
        // so read in that 128-byte header and continue
        // as before.
        byte[] bbHeader = new byte[128];
        //noinspection ResultOfMethodCallIgnored
        fis.read(bbHeader);
      }

      load(micropolis, dis);
    }

    return micropolis;
  }

  public static void load(final Micropolis micropolis, final DataInputStream dis)
      throws IOException {
    final History history = micropolis.getHistory();
    loadHistoryArray(history.getRes(), dis);
    loadHistoryArray(history.getCom(), dis);
    loadHistoryArray(history.getInd(), dis);
    loadHistoryArray(history.getCrime(), dis);
    loadHistoryArray(history.getPollution(), dis);
    loadHistoryArray(history.getMoney(), dis);
    loadMisc(micropolis, dis);
    loadMap(micropolis, dis);
    checkPowerMap(micropolis);
    micropolis.fireWholeMapChanged();
    micropolis.fireDemandChanged();
    micropolis.fireFundsChanged();
  }

  public static void loadMap(final Micropolis micropolis, final DataInput dis) throws IOException {
    final char[][] map = micropolis.getMap();

    for (int x = 0; x < Micropolis.DEFAULT_WIDTH; x++) {
      for (int y = 0; y < Micropolis.DEFAULT_HEIGHT; y++) {
        int z = dis.readShort();
        z &=
            ~(1024 | 2048 | 4096 | 8192
                | 16384); // clear ZONEBIT,ANIMBIT,BULLBIT,BURNBIT,CONDBIT on import
        map[y][x] = (char) z;
      }
    }
  }

  public static void loadHistoryArray(int[] array, DataInput dis) throws IOException {
    for (int i = 0; i < 240; i++) {
      array[i] = dis.readShort();
    }
  }

  public static void loadMisc(final Micropolis micropolis, final DataInput dis) throws IOException {
    dis.readShort(); // [0]... ignored?
    dis.readShort(); // [1] externalMarket, ignored
    micropolis.setResPop(dis.readShort()); // [2-4] populations
    micropolis.setComPop(dis.readShort());
    micropolis.setIndPop(dis.readShort());
    micropolis.setResValue(dis.readShort()); // [5-7] values
    micropolis.setComValue(dis.readShort());
    micropolis.setIndValue(dis.readShort());
    micropolis.setCityTime(dis.readInt()); // [8-9] city time
    micropolis.setCrimeRamp(dis.readShort()); // [10]
    micropolis.setPolluteRamp(dis.readShort());
    micropolis.setLandValueAverage(dis.readShort()); // [12]
    micropolis.setCrimeAverage(dis.readShort());
    micropolis.setPollutionAverage(dis.readShort()); // [14]
    micropolis.setGameLevel(dis.readShort());
    final CityEval evaluation = micropolis.getEvaluation();
    evaluation.setCityClass(dis.readShort()); // [16]
    evaluation.setCityScore(dis.readShort());

    for (int i = 18; i < 50; i++) {
      dis.readShort();
    }

    final CityBudget budget = micropolis.getBudget();
    budget.setTotalFunds(dis.readInt()); // [50-51] total funds
    micropolis.setAutoBulldoze(dis.readShort() != 0); // 52
    micropolis.setAutoBudget(dis.readShort() != 0);
    micropolis.setAutoGo(dis.readShort() != 0); // 54
    dis.readShort(); // userSoundOn (this setting not saved to game file in this edition of the
    // game)
    micropolis.setCityTax(dis.readShort()); // 56
    micropolis.setTaxEffect(micropolis.getCityTax());
    int simSpeedAsInt = dis.readShort();
    micropolis.setSimSpeed(
        simSpeedAsInt >= 0 && simSpeedAsInt <= 4 ? Speed.values()[simSpeedAsInt] : Speed.NORMAL);
    convertToPercentages(micropolis, dis);
    checkAgainstRestraints(micropolis, evaluation);
  }

  private static void convertToPercentages(Micropolis micropolis, DataInput dis)
      throws IOException {
    // read budget numbers, convert them to percentages
    //
    long n = dis.readInt(); // 58,59... police percent
    micropolis.setPolicePercent(n / DOUBLE_64K);
    n = dis.readInt(); // 60,61... fire percent
    micropolis.setFirePercent(n / DOUBLE_64K);
    n = dis.readInt(); // 62,63... road percent
    micropolis.setRoadPercent(n / DOUBLE_64K);

    for (int i = 64; i < 120; i++) {
      dis.readShort();
    }
  }

  private static void checkAgainstRestraints(Micropolis micropolis, CityEval evaluation) {
    if (micropolis.getCityTime() < 0) {
      micropolis.setCityTime(0);
    }

    if (micropolis.getCityTax() < 0 || micropolis.getCityTax() > 20) {
      micropolis.setCityTax(7);
    }

    final int gameLevel = micropolis.getGameLevel();

    if (gameLevel < 0 || gameLevel > 2) {
      micropolis.setGameLevel(0);
    }

    final int cityClass = evaluation.getCityClass();

    if (cityClass < 0 || cityClass > 5) {
      evaluation.setCityClass(0);
    }

    if (evaluation.getCityScore() < 1 || evaluation.getCityScore() > 999) {
      evaluation.setCityScore(500);
    }

    micropolis.setResCap(false);
    micropolis.setComCap(false);
    micropolis.setIndCap(false);
  }

  public static void checkPowerMap(final Micropolis micropolis) {
    micropolis.setCoalCount(0);
    micropolis.setNuclearCount(0);
    final List<CityLocation> powerPlants = micropolis.getPowerPlants();
    final char[][] map = micropolis.getMap();
    powerPlants.clear();

    for (int y = 0; y < map.length; y++) {
      for (int x = 0; x < map[y].length; x++) {
        int tile = micropolis.getTile(x, y);

        if (tile == TileConstants.NUCLEAR) {
          micropolis.incrementNuclearCount();
          powerPlants.add(new CityLocation(x, y));
        } else if (tile == TileConstants.POWERPLANT) {
          micropolis.incrementCoalCount();
          powerPlants.add(new CityLocation(x, y));
        }
      }
    }

    PowerScanner.powerScan(micropolis);
  }
}
