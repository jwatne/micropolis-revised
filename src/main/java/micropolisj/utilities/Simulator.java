package micropolisj.utilities;

import static micropolisj.engine.Micropolis.TAXFREQ;
import static micropolisj.engine.Micropolis.smoothFirePoliceMap;
import static micropolisj.engine.TileConstants.*;
import static micropolisj.engine.TileConstants.isConstructed;

import java.util.Random;
import micropolisj.engine.*;

/** Utilities for running the simulation on a Micropolis instance. */
public class Simulator {
  private static final int[] TaxTable = {
    200, 150, 120, 100, 80, 50, 30, 0, -10, -40, -100, -150, -200, -250, -300, -350, -400, -450,
    -500, -550, -600
  };

  public static void step(final Micropolis micropolis) {
    micropolis.setFcycle((micropolis.getFcycle() + 1) % 1024);
    Simulator.simulate(micropolis, micropolis.getFcycle() % 16);
  }

  public static void simulate(final Micropolis micropolis, final int mod16) {
    int band = micropolis.getWidth() / 8;
    final int cityTime = micropolis.getCityTime();

    switch (mod16) {
      case 0:
        startNewDay(micropolis, cityTime);
        break;
      case 1:
      case 2:
      case 3:
      case 4:
      case 5:
      case 6:
      case 7:
        // Common pattern for 1-7:
        mapScan((mod16 - 1) * band, mod16 * band, micropolis);
        break;
      case 8:
        mapScan(7 * band, micropolis.getWidth(), micropolis);
        break;
      case 9:
        handleCensusAndTaxCollection(micropolis, cityTime);
        break;
      case 10:
        checkGrowthRateAndTrafficLevelAndFireMessages(micropolis);
        break;
      case 11:
        handlePowerScan(micropolis);
        break;
      case 12:
        ptlScan(micropolis);
        break;
      case 13:
        crimeScan(micropolis);
        break;
      case 14:
        PopulationDensityScanner.popDenScan(micropolis);
        break;
      case 15:
        checkFireAndDisasters(micropolis);
        break;
      default:
        throw new RuntimeException("unreachable");
    }
  }

  private static void checkFireAndDisasters(Micropolis micropolis) {
    fireAnalysis(micropolis);
    doDisasters(micropolis);
  }

  private static void handlePowerScan(Micropolis micropolis) {
    PowerScanner.powerScan(micropolis);
    micropolis.fireMapOverlayDataChanged();
  }

  private static void checkGrowthRateAndTrafficLevelAndFireMessages(Micropolis micropolis) {
    if (micropolis.getScycle() % 5 == 0) { // every ~10 weeks
      decROGMem(micropolis);
    }

    decTrafficMem(micropolis);
    micropolis.fireMapOverlayDataChanged(); // TDMAP
    micropolis.fireMapOverlayDataChanged(); // RDMAP
    micropolis.fireMapOverlayDataChanged(); // ALMAP
    micropolis.fireMapOverlayDataChanged(); // REMAP
    micropolis.fireMapOverlayDataChanged(); // COMAP
    micropolis.fireMapOverlayDataChanged(); // INMAP
    MessageUtilities.doMessages(micropolis);
  }

  private static void handleCensusAndTaxCollection(Micropolis micropolis, int cityTime) {
    if (cityTime % Micropolis.CENSUSRATE == 0) {
      takeCensus(micropolis);

      if (cityTime % (Micropolis.CENSUSRATE * 12) == 0) {
        takeCensus2(micropolis);
      }

      fireCensusChanged(micropolis);
    }

    collectTaxPartial(micropolis);

    if (cityTime % TAXFREQ == 0) {
      collectTax(micropolis);
      micropolis.getEvaluation().cityEvaluation();
    }
  }

  private static void startNewDay(Micropolis micropolis, int cityTime) {
    final int scycle = (micropolis.getScycle() + 1) % 1024;
    micropolis.setScycle(scycle);
    micropolis.setCityTime(cityTime + 1);

    if (scycle % 2 == 0) {
      setValues(micropolis);
    }

    micropolis.clearCensus();
  }

  private static void setValues(Micropolis micropolis) {
    calculateResidentialValue(micropolis);
    calculateCommercialValue(micropolis);
    calculateIndustryValue(micropolis);
    micropolis.fireDemandChanged();
  }

  private static void calculateResidentialValue(Micropolis micropolis) {
    double normResPop = micropolis.getResPop() / 8.0;
    micropolis.setTotalPop((int) (normResPop + micropolis.getComPop() + micropolis.getIndPop()));
    double resRatio = getResRatio(micropolis);
    // ratios are velocity changes to values
    int resValue = micropolis.getResValue();
    resValue += (int) resRatio;

    if (resValue > 2000) resValue = 2000;
    else if (resValue < -2000) resValue = -2000;

    if (micropolis.isResCap() && resValue > 0) {
      // residents demand stadium
      resValue = 0;
    }

    // Set values that were recalculated above.
    micropolis.setResValue(resValue);
  }

  private static double getResRatio(Micropolis micropolis) {
    double normResPop = micropolis.getResPop() / 8.0;
    final History history = micropolis.getHistory();
    double employment =
        normResPop != 0.0 ? (history.getCom()[1] + history.getInd()[1]) / normResPop : 1;
    double migration = normResPop * (employment - 1);
    final double birthRate = 0.02;
    double births = normResPop * birthRate;
    double projectedResPop = normResPop + migration + births;
    final int gameLevel = micropolis.getGameLevel();
    double resRatio;
    resRatio = normResPop != 0 ? projectedResPop / normResPop : 1.3;

    if (resRatio > 2.0) resRatio = 2.0;

    int z2 = Math.min(20, micropolis.getTaxEffect() + gameLevel);
    resRatio = (resRatio - 1) * 600 + TaxTable[z2];
    return resRatio;
  }

  private static void calculateCommercialValue(Micropolis micropolis) {
    final int gameLevel = micropolis.getGameLevel();
    int z2 = Math.min(20, micropolis.getTaxEffect() + gameLevel);
    final int comPop = micropolis.getComPop();
    double normResPop = micropolis.getResPop() / 8.0;
    final History history = micropolis.getHistory();
    double temp = history.getCom()[1] + history.getInd()[1];
    final int indPop = micropolis.getIndPop();
    double laborBase = getLaborBase(temp, history);
    double internalMarket = (normResPop + comPop + indPop) / 3.7;
    double projectedComPop = internalMarket * laborBase;
    double comRatio = comPop != 0 ? projectedComPop / comPop : projectedComPop;

    if (comRatio > 2.0) comRatio = 2.0;

    comRatio = (comRatio - 1) * 600 + TaxTable[z2];
    int comValue = micropolis.getComValue();
    comValue += (int) comRatio;

    if (comValue > 1500) comValue = 1500;
    else if (comValue < -1500) comValue = -1500;

    if (micropolis.isComCap() && comValue > 0) {
      // commerce demands airport
      comValue = 0;
    }

    micropolis.setComValue(comValue);
  }

  private static void calculateIndustryValue(Micropolis micropolis) {
    final History history = micropolis.getHistory();
    final int gameLevel = micropolis.getGameLevel();
    final int z2 = Math.min(20, micropolis.getTaxEffect() + gameLevel);

    double temp =
        switch (gameLevel) {
          case 0 -> 1.2;
          case 1 -> 1.1;
          case 2 -> 0.98;
          default -> 1.0;
        };

    double laborBase = getLaborBase(temp, history);
    final int indPop = micropolis.getIndPop();
    double projectedIndPop = indPop * laborBase * temp;

    if (projectedIndPop < 5.0) projectedIndPop = 5.0;

    double indRatio = indPop != 0 ? projectedIndPop / indPop : projectedIndPop;

    if (indRatio > 2.0) indRatio = 2.0;

    indRatio = (indRatio - 1) * 600 + TaxTable[z2];
    int indValue = micropolis.getIndValue();
    indValue += (int) indRatio;

    if (indValue > 1500) indValue = 1500;
    else if (indValue < -1500) indValue = -1500;

    if (micropolis.isIndCap() && indValue > 0) {
      // industry demands seaport
      indValue = 0;
    }

    micropolis.setIndValue(indValue);
  }

  private static double getLaborBase(final double temp, final History history) {
    double laborBase = temp != 0.0 ? history.getRes()[1] / temp : 1;
    // clamp laborBase to between 0.0 and 1.3
    laborBase = Math.max(0.0, Math.min(1.3, laborBase));
    return laborBase;
  }

  private static void mapScan(int x0, int x1, Micropolis micropolis) {
    for (int x = x0; x < x1; x++) {
      for (int y = 0; y < micropolis.getHeight(); y++) {
        mapScanTile(x, y, micropolis);
      }
    }
  }

  // called every several cycles; this takes the census data collected in this
  // cycle and records it to the history
  //
  private static void takeCensus(Micropolis micropolis) {
    int resMax = 0;
    int comMax = 0;
    int indMax = 0;
    final History history = micropolis.getHistory();

    for (int i = 118; i >= 0; i--) {
      if (history.getRes()[i] > resMax) resMax = history.getRes()[i];

      if (history.getCom()[i] > comMax) comMax = history.getRes()[i];

      if (history.getInd()[i] > indMax) indMax = history.getInd()[i];

      history.getRes()[i + 1] = history.getRes()[i];
      history.getCom()[i + 1] = history.getCom()[i];
      history.getInd()[i + 1] = history.getInd()[i];
      history.getCrime()[i + 1] = history.getCrime()[i];
      history.getPollution()[i + 1] = history.getPollution()[i];
      history.getMoney()[i + 1] = history.getMoney()[i];
    }

    final int resPop = micropolis.getResPop();
    final int comPop = micropolis.getComPop();
    final int indPop = micropolis.getIndPop();
    history.getRes()[0] = resPop / 8;
    history.getCom()[0] = comPop;
    history.getInd()[0] = indPop;
    int crimeRamp = micropolis.getCrimeRamp();
    crimeRamp += (micropolis.getCrimeAverage() - crimeRamp) / 4;
    history.getCrime()[0] = Math.min(255, crimeRamp);
    micropolis.setCrimeRamp(crimeRamp);
    int polluteRamp = micropolis.getPolluteRamp();
    polluteRamp += (micropolis.getPollutionAverage() - polluteRamp) / 4;
    micropolis.setPolluteRamp(polluteRamp);
    history.getPollution()[0] = Math.min(255, polluteRamp);
    int moneyScaled = micropolis.getCashFlow() / 20 + 128;

    if (moneyScaled < 0) moneyScaled = 0;
    if (moneyScaled > 255) moneyScaled = 255;

    history.getMoney()[0] = moneyScaled;
    history.setCityTime(micropolis.getCityTime());
    micropolis.setNeedHospital(Integer.compare(resPop / 256, micropolis.getHospitalCount()));
    micropolis.setNeedChurch(Integer.compare(resPop / 256, micropolis.getChurchCount()));
  }

  private static void takeCensus2(final Micropolis micropolis) {
    // update long term graphs
    int resMax = 0;
    int comMax = 0;
    int indMax = 0;
    final History history = micropolis.getHistory();
    final int[] historyRes = history.getRes();
    final int[] historyCom = history.getCom();
    final int[] historyInd = history.getInd();
    final int[] historyCrime = history.getCrime();
    final int[] historyPollution = history.getPollution();
    final int[] historyMoney = history.getMoney();

    for (int i = 238; i >= 120; i--) {
      if (historyRes[i] > resMax) resMax = historyRes[i];

      if (historyCom[i] > comMax) comMax = historyRes[i];

      if (historyInd[i] > indMax) indMax = historyInd[i];

      historyRes[i + 1] = historyRes[i];
      historyCom[i + 1] = historyCom[i];
      historyInd[i + 1] = historyInd[i];
      historyCrime[i + 1] = historyCrime[i];
      historyPollution[i + 1] = historyPollution[i];
      historyMoney[i + 1] = historyMoney[i];
    }

    historyRes[120] = micropolis.getResPop() / 8;
    historyCom[120] = micropolis.getComPop();
    historyInd[120] = micropolis.getIndPop();
    historyCrime[120] = historyCrime[0];
    historyPollution[120] = historyPollution[0];
    historyMoney[120] = historyMoney[0];
  }

  private static void collectTaxPartial(final Micropolis micropolis) {
    micropolis.setLastRoadTotal(micropolis.getRoadTotal());
    micropolis.setLastRailTotal(micropolis.getRailTotal());
    micropolis.setLastTotalPop(micropolis.getTotalPop());
    micropolis.setLastFireStationCount(micropolis.getLastFireStationCount());
    micropolis.setLastPoliceCount(micropolis.getPoliceCount());
    final BudgetNumbers b = BudgetGenerator.generateBudget(micropolis);
    final CityBudget budget = micropolis.getBudget();
    budget.setTaxFund(budget.getTaxFund() + b.getTaxIncome());
    budget.setRoadFundEscrow(budget.getRoadFundEscrow() - b.getRoadFunded());
    budget.setFireFundEscrow(budget.getFireFundEscrow() - b.getFireFunded());
    budget.setPoliceFundEscrow(budget.getPoliceFundEscrow() - b.getPoliceFunded());
    micropolis.setTaxEffect(b.getTaxRate());
    micropolis.setRoadEffect(
        b.getRoadRequest() != 0
            ? (int) Math.floor(32.0 * b.getRoadFunded() / b.getRoadRequest())
            : 32);
    micropolis.setPoliceEffect(
        b.getPoliceRequest() != 0
            ? (int) Math.floor(1000.0 * b.getPoliceFunded() / b.getPoliceRequest())
            : 1000);
    micropolis.setFireEffect(
        b.getFireRequest() != 0
            ? (int) Math.floor(1000.0 * b.getFireFunded() / b.getFireRequest())
            : 1000);
  }

  private static void collectTax(final Micropolis micropolis) {
    final CityBudget budget = micropolis.getBudget();
    int revenue = budget.getTaxFund() / TAXFREQ;
    int expenses =
        -(budget.getRoadFundEscrow() + budget.getFireFundEscrow() + budget.getPoliceFundEscrow())
            / TAXFREQ;
    FinancialHistory hist = new FinancialHistory();
    hist.setCityTime(micropolis.getCityTime());
    hist.setTaxIncome(revenue);
    hist.setOperatingExpenses(expenses);
    final int cashFlow = revenue - expenses;
    micropolis.setCashFlow(cashFlow);
    micropolis.spend(-cashFlow);
    hist.setTotalFunds(budget.getTotalFunds());
    micropolis.getFinancialHistory().addFirst(hist);
    budget.setTaxFund(0);
    budget.setRoadFundEscrow(0);
    budget.setFireFundEscrow(0);
    budget.setPoliceFundEscrow(0);
  }

  private static void fireCensusChanged(Micropolis micropolis) {
    for (CityListener l : micropolis.getCityListeners()) {
      l.censusChanged();
    }
  }

  // tends to empty RateOGMem[][]
  private static void decROGMem(final Micropolis micropolis) {
    final int[][] rateOGMem = micropolis.getRateOGMem();

    for (int y = 0; y < rateOGMem.length; y++) {
      for (int x = 0; x < rateOGMem[y].length; x++) {
        int z = rateOGMem[y][x];

        if (z == 0) continue;

        if (z > 0) {
          rateOGMem[y][x]--;

          if (z > 200) {
            rateOGMem[y][x] = 200; // prevent overflow?
          }

          continue;
        }

        rateOGMem[y][x]++;

        if (z < -200) {
          rateOGMem[y][x] = -200;
        }
      }
    }
  }

  // tends to empty trfDensity
  private static void decTrafficMem(final Micropolis micropolis) {
    final int[][] trfDensity = micropolis.getTrfDensity();

    for (int y = 0; y < trfDensity.length; y++) {
      for (int x = 0; x < trfDensity[y].length; x++) {
        int z = trfDensity[y][x];

        if (z != 0) {
          if (z > 200) trfDensity[y][x] = z - 34;
          else if (z > 24) trfDensity[y][x] = z - 24;
          else trfDensity[y][x] = 0;
        }
      }
    }
  }

  private static void crimeScan(Micropolis micropolis) {
    int[][] policeMap = micropolis.getPoliceMap();
    policeMap = smoothFirePoliceMap(policeMap);
    policeMap = smoothFirePoliceMap(policeMap);
    policeMap = smoothFirePoliceMap(policeMap);
    final int[][] policeMapEffect = micropolis.getPoliceMapEffect();

    for (int sy = 0; sy < policeMap.length; sy++) {
      System.arraycopy(policeMap[sy], 0, policeMapEffect[sy], 0, policeMap[sy].length);
    }

    int count = 0;
    int sum = 0;
    int cmax = 0;
    final int[][] landValueMem = micropolis.getLandValueMem();
    final int[][] crimeMem = micropolis.getCrimeMem();
    final int[][] popDensity = micropolis.getPopDensity();
    final Random random = micropolis.getRandom();

    for (int hy = 0; hy < landValueMem.length; hy++) {
      for (int hx = 0; hx < landValueMem[hy].length; hx++) {
        int val = landValueMem[hy][hx];

        if (val == 0) {
          crimeMem[hy][hx] = 0;
        } else {
          count++;
          int z = 128 - val + popDensity[hy][hx];
          z = Math.min(300, z);
          z -= policeMap[hy / 4][hx / 4];
          z = Math.min(250, z);
          z = Math.max(0, z);
          crimeMem[hy][hx] = z;
          sum += z;

          if (z > cmax || z == cmax && random.nextInt(4) == 0) {
            cmax = z;
          }
        }
      }
    }

    micropolis.setPoliceMap(policeMap);
    micropolis.setCrimeAverage(count != 0 ? sum / count : 0);
    micropolis.fireMapOverlayDataChanged();
  }

  private static void doDisasters(Micropolis micropolis) {
    int floodCnt = micropolis.getFloodCnt();

    if (floodCnt > 0) {
      floodCnt--;
      micropolis.setFloodCnt(floodCnt);
    }

    final int[] disChance = {480, 240, 60};

    if (micropolis.isNoDisasters()) return;

    final Random random = micropolis.getRandom();

    if (random.nextInt(disChance[micropolis.getGameLevel()] + 1) != 0) return;

    switch (random.nextInt(9)) {
      case 0:
      case 1:
        micropolis.setFire();
        break;
      case 2:
      case 3:
        DisasterGenerator.makeFlood(micropolis);
        break;
      case 4:
        break;
      case 5:
        DisasterGenerator.makeTornado(micropolis);
        break;
      case 6:
        DisasterGenerator.makeEarthquake(micropolis);
        break;
      case 7:
      case 8:
        if (micropolis.getPollutionAverage() > 60) {
          DisasterGenerator.makeMonster(micropolis);
        }

        break;
    }
  }

  private static void fireAnalysis(Micropolis micropolis) {
    int[][] fireStMap = micropolis.getFireStMap();
    fireStMap = smoothFirePoliceMap(fireStMap);
    fireStMap = smoothFirePoliceMap(fireStMap);
    fireStMap = smoothFirePoliceMap(fireStMap);
    final int[][] fireRate = micropolis.getFireRate();

    for (int sy = 0; sy < fireStMap.length; sy++) {
      System.arraycopy(fireStMap[sy], 0, fireRate[sy], 0, fireStMap[sy].length);
    }

    micropolis.setFireStMap(fireStMap);
    micropolis.fireMapOverlayDataChanged();
  }

  // power, terrain, land value
  private static void ptlScan(Micropolis micropolis) {
    int qX = (micropolis.getWidth() + 3) / 4;
    int qY = (micropolis.getHeight() + 3) / 4;
    int[][] qtem = new int[qY][qX];
    int[][] tem = calculateLandValues(micropolis, qtem);
    tem = Micropolis.doSmooth(tem);
    tem = Micropolis.doSmooth(tem);
    doPollutionScan(micropolis, tem);
    micropolis.setTerrainMem(Micropolis.smoothTerrain(qtem));
    micropolis.fireMapOverlayDataChanged(); // PLMAP
    micropolis.fireMapOverlayDataChanged(); // LVMAP
  }

  private static int[][] calculateLandValues(final Micropolis micropolis, final int[][] qtem) {
    final int hwldx = (micropolis.getWidth() + 1) / 2;
    final int hwldy = (micropolis.getHeight() + 1) / 2;
    final int[][] tem = new int[hwldy][hwldx];
    int landValueTotal = 0;
    int landValueCount = 0;

    final int[][] landValueMem = micropolis.getLandValueMem();

    for (int x = 0; x < hwldx; x++) {
      for (int y = 0; y < hwldy; y++) {
        int plevel = 0;
        int lvflag = 0;
        int zx = 2 * x;
        int zy = 2 * y;

        for (int mx = zx; mx <= zx + 1; mx++) {
          for (int my = zy; my <= zy + 1; my++) {
            int tile = micropolis.getTile(mx, my);

            if (tile != DIRT) {
              if (tile < TileConstants.RUBBLE) // natural land features
              {
                // inc terrainMem
                qtem[y / 2][x / 2] += 15;
                continue;
              }

              plevel += getPollutionValue(tile);

              if (isConstructed(tile)) lvflag++;
            }
          }
        }

        if (plevel < 0) plevel = 250; // ?

        if (plevel > 255) plevel = 255;

        tem[y][x] = plevel;

        if (lvflag == 0) {
          landValueMem[y][x] = 0;
        } else {
          // land value equation
          final int dis = getDis(micropolis, x, y);
          landValueMem[y][x] = dis;
          landValueTotal += dis;
          landValueCount++;
        }
      }
    }

    micropolis.setLandValueAverage(landValueCount != 0 ? landValueTotal / landValueCount : 0);
    return tem;
  }

  private static int getDis(final Micropolis micropolis, final int x, final int y) {
    final int[][] terrainMem = micropolis.getTerrainMem();
    final int[][] pollutionMem = micropolis.getPollutionMem();
    final int[][] crimeMem = micropolis.getCrimeMem();
    int dis = 34 - micropolis.getDisCC(x, y);
    dis *= 4;
    dis += terrainMem[y / 2][x / 2];
    dis -= pollutionMem[y][x];

    if (crimeMem[y][x] > 190) {
      dis -= 20;
    }

    if (dis > 250) dis = 250;

    if (dis < 1) dis = 1;

    return dis;
  }

  private static void doPollutionScan(final Micropolis micropolis, final int[][] tem) {
    final int hwldx = (micropolis.getWidth() + 1) / 2;
    final int hwldy = (micropolis.getHeight() + 1) / 2;
    final int[][] pollutionMem = micropolis.getPollutionMem();
    int pcount = 0;
    int ptotal = 0;
    int pmax = 0;
    final Random random = micropolis.getRandom();

    for (int x = 0; x < hwldx; x++) {
      for (int y = 0; y < hwldy; y++) {
        int z = tem[y][x];
        pollutionMem[y][x] = z;

        if (z != 0) {
          pcount++;
          ptotal += z;

          if (z > pmax || z == pmax && random.nextInt(4) == 0) {
            pmax = z;
            micropolis.setPollutionMaxLocationX(2 * x);
            micropolis.setPollutionMaxLocationY(2 * y);
          }
        }
      }
    }

    micropolis.setPollutionAverage(pcount != 0 ? ptotal / pcount : 0);
  }

  private static void mapScanTile(final int xpos, final int ypos, Micropolis micropolis) {
    final int tile = micropolis.getTile(xpos, ypos);
    String behaviorStr = getTileBehavior(tile);

    if (behaviorStr == null) {
      return; // nothing to do
    }

    TileBehavior b = micropolis.getTileBehaviors().get(behaviorStr);

    if (b != null) {
      b.processTile(xpos, ypos);
    } else {
      throw new RuntimeException("Unknown behavior: " + behaviorStr);
    }
  }
}
