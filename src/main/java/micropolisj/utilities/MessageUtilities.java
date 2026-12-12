package micropolisj.utilities;

import micropolisj.engine.CityListener;
import micropolisj.engine.CityLocation;
import micropolisj.engine.Micropolis;
import micropolisj.engine.MicropolisMessage;
import micropolisj.model.ZoneCount;

/// Utilities for displaying messages upon triggering events for a given Micropolis game.
public class MessageUtilities {
  /// Display messages on triggering events for the specified game.
  ///
  /// @param micropolis the game to which messages are to be displayed.
  public static void doMessages(final Micropolis micropolis) {
    // MORE (scenario stuff)
    checkGrowth(micropolis);
    final ZoneCount zoneCount = micropolis.getZoneCount();
    final int nuclearCount = micropolis.getNuclearCount();
    int totalZoneCount = zoneCount.getTotalZoneCount();
    int powerCount = nuclearCount + micropolis.getCoalCount();
    final int cityTime = micropolis.getCityTime();
    final int roadTotal = micropolis.getRoadTotal();
    final int railTotal = micropolis.getRailTotal();
    final int resPop = micropolis.getResPop();
    final int indPop = micropolis.getIndPop();
    final int comPop = micropolis.getComPop();
    final int totalPop = micropolis.getTotalPop();
    final int fireStationCount = micropolis.getFireStationCount();
    final int policeCount = micropolis.getPoliceCount();
    final int roadEffect = micropolis.getRoadEffect();
    int z = cityTime % 64;

    MicropolisMessage message =
        switch (z) {
          case 1 ->
              getMessageForPopulation(
                  totalZoneCount / 4, zoneCount.getResZoneCount(), MicropolisMessage.NEED_RES);
          case 5 ->
              getMessageForPopulation(
                  totalZoneCount / 8, zoneCount.getComZoneCount(), MicropolisMessage.NEED_COM);
          case 10 ->
              getMessageForPopulation(
                  totalZoneCount / 8, zoneCount.getIndZoneCount(), MicropolisMessage.NEED_IND);
          case 14 ->
              totalZoneCount > 10 && totalZoneCount * 2 > roadTotal
                  ? MicropolisMessage.NEED_ROADS
                  : null;
          case 18 ->
              totalZoneCount > 50 && totalZoneCount > railTotal
                  ? MicropolisMessage.NEED_RAILS
                  : null;
          case 22 -> totalZoneCount > 10 && powerCount == 0 ? MicropolisMessage.NEED_POWER : null;
          case 26 -> {
            micropolis.setResCap(resPop > 500 && micropolis.getStadiumCount() == 0);
            yield micropolis.isResCap() ? MicropolisMessage.NEED_STADIUM : null;
          }
          case 28 -> {
            micropolis.setIndCap(indPop > 70 && micropolis.getSeaportCount() == 0);
            yield micropolis.isIndCap() ? MicropolisMessage.NEED_SEAPORT : null;
          }
          case 30 -> {
            micropolis.setComCap(comPop > 100 && micropolis.getAirportCount() == 0);
            yield micropolis.isComCap() ? MicropolisMessage.NEED_AIRPORT : null;
          }
          case 32 -> {
            int tm = zoneCount.getTotalUnpoweredAndPoweredZoneCount();
            yield tm != 0 && (double) zoneCount.getPoweredZoneCount() / tm < 0.7
                ? MicropolisMessage.BLACKOUTS
                : null;
          }
          case 35 ->
              micropolis.getPollutionAverage() > 60 // consider changing threshold to 80
                  ? MicropolisMessage.HIGH_POLLUTION
                  : null;
          case 42 -> micropolis.getCrimeAverage() > 100 ? MicropolisMessage.HIGH_CRIME : null;
          case 45 ->
              totalPop > 60 && fireStationCount == 0 ? MicropolisMessage.NEED_FIRESTATION : null;
          case 48 -> totalPop > 60 && policeCount == 0 ? MicropolisMessage.NEED_POLICE : null;
          case 51 -> micropolis.getCityTax() > 12 ? MicropolisMessage.HIGH_TAXES : null;
          case 54 ->
              roadEffect < 20 && roadTotal > 30 ? MicropolisMessage.ROADS_NEED_FUNDING : null;
          case 57 ->
              micropolis.getFireEffect() < 700 && totalPop > 20
                  ? MicropolisMessage.FIRE_NEED_FUNDING
                  : null;
          case 60 ->
              micropolis.getPoliceEffect() < 700 && totalPop > 20
                  ? MicropolisMessage.POLICE_NEED_FUNDING
                  : null;
          case 63 -> micropolis.getTrafficAverage() > 60 ? MicropolisMessage.HIGH_TRAFFIC : null;
          default -> null;
        };

    sendMessage(message, micropolis);
  }

  private static MicropolisMessage getMessageForPopulation(
      int zoneCountFraction, int zoneCountChecked, MicropolisMessage micropolisMessage) {
    return zoneCountFraction >= zoneCountChecked ? micropolisMessage : null;
  }

  private static void checkGrowth(final Micropolis micropolis) {
    final int cityTime = micropolis.getCityTime();
    final int resPop = micropolis.getResPop();
    final int comPop = micropolis.getComPop();
    final int indPop = micropolis.getIndPop();
    final int cityPopulation = micropolis.getCityPopulation();

    if (cityTime % 4 == 0) {
      int newPop = (resPop + comPop * 8 + indPop * 8) * 20;

      if (cityPopulation != 0) {
        MicropolisMessage z = getPopulationLevelMessage(cityPopulation, newPop);

        if (z != null) {
          sendMessage(z, micropolis);
        }
      }

      micropolis.setCityPopulation(newPop);
    }
  }

  private static MicropolisMessage getPopulationLevelMessage(int cityPopulation, int newPop) {
    MicropolisMessage z = null;

    if (cityPopulation < 500000 && newPop >= 500000) {
      z = MicropolisMessage.POP_500K_REACHED;
    } else if (cityPopulation < 100000 && newPop >= 100000) {
      z = MicropolisMessage.POP_100K_REACHED;
    } else if (cityPopulation < 50000 && newPop >= 50000) {
      z = MicropolisMessage.POP_50K_REACHED;
    } else if (cityPopulation < 10000 && newPop >= 10000) {
      z = MicropolisMessage.POP_10K_REACHED;
    } else if (cityPopulation < 2000 && newPop >= 2000) {
      z = MicropolisMessage.POP_2K_REACHED;
    }
    return z;
  }

  public static void sendMessage(final MicropolisMessage message, final Micropolis micropolis) {
    if (message != null) {
      fireCityMessage(message, null, micropolis);
    }
  }

  public static void fireCityMessage(
      final MicropolisMessage message, final CityLocation loc, final Micropolis micropolis) {

    for (CityListener l : micropolis.getCityListeners()) {
      l.cityMessage(message, loc);
    }
  }

  public static void sendMessageAt(
      final MicropolisMessage message, final int x, final int y, final Micropolis micropolis) {
    fireCityMessage(message, new CityLocation(x, y), micropolis);
  }
}
