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

    switch (z) {
      case 1:
        if (totalZoneCount / 4 >= zoneCount.getResZoneCount()) {
          sendMessage(MicropolisMessage.NEED_RES, micropolis);
        }
        break;
      case 5:
        if (totalZoneCount / 8 >= zoneCount.getComZoneCount()) {
          sendMessage(MicropolisMessage.NEED_COM, micropolis);
        }
        break;
      case 10:
        if (totalZoneCount / 8 >= zoneCount.getIndZoneCount()) {
          sendMessage(MicropolisMessage.NEED_IND, micropolis);
        }
        break;
      case 14:
        if (totalZoneCount > 10 && totalZoneCount * 2 > roadTotal) {
          sendMessage(MicropolisMessage.NEED_ROADS, micropolis);
        }
        break;
      case 18:
        if (totalZoneCount > 50 && totalZoneCount > railTotal) {
          sendMessage(MicropolisMessage.NEED_RAILS, micropolis);
        }
        break;
      case 22:
        if (totalZoneCount > 10 && powerCount == 0) {
          sendMessage(MicropolisMessage.NEED_POWER, micropolis);
        }
        break;
      case 26:
        micropolis.setResCap(resPop > 500 && micropolis.getFireStationCount() == 0);

        if (micropolis.isResCap()) {
          sendMessage(MicropolisMessage.NEED_STADIUM, micropolis);
        }
        break;
      case 28:
        micropolis.setIndCap(indPop > 70 && micropolis.getSeaportCount() == 0);

        if (micropolis.isIndCap()) {
          sendMessage(MicropolisMessage.NEED_SEAPORT, micropolis);
        }

        break;
      case 30:
        micropolis.setComCap(comPop > 100 && micropolis.getAirportCount() == 0);

        if (micropolis.isComCap()) {
          sendMessage(MicropolisMessage.NEED_AIRPORT, micropolis);
        }
        break;
      case 32:
        int tm = zoneCount.getTotalUnpoweredAndPoweredZoneCount();
        if (tm != 0) {
          if ((double) zoneCount.getPoweredZoneCount() / tm < 0.7) {
            sendMessage(MicropolisMessage.BLACKOUTS, micropolis);
          }
        }
        break;
      case 35:
        if (micropolis.getPollutionAverage() > 60) { // consider changing threshold to 80
          sendMessage(MicropolisMessage.HIGH_POLLUTION, micropolis);
        }

        break;
      case 42:
        if (micropolis.getCrimeAverage() > 100) {
          sendMessage(MicropolisMessage.HIGH_CRIME, micropolis);
        }

        break;
      case 45:
        if (totalPop > 60 && fireStationCount == 0) {
          sendMessage(MicropolisMessage.NEED_FIRESTATION, micropolis);
        }
        break;
      case 48:
        if (totalPop > 60 && policeCount == 0) {
          sendMessage(MicropolisMessage.NEED_POLICE, micropolis);
        }
        break;
      case 51:
        if (micropolis.getCityTax() > 12) {
          sendMessage(MicropolisMessage.HIGH_TAXES, micropolis);
        }

        break;
      case 54:
        if (roadEffect < 20 && roadTotal > 30) {
          sendMessage(MicropolisMessage.ROADS_NEED_FUNDING, micropolis);
        }
        break;
      case 57:
        if (micropolis.getFireEffect() < 700 && totalPop > 20) {
          sendMessage(MicropolisMessage.FIRE_NEED_FUNDING, micropolis);
        }
        break;
      case 60:
        if (micropolis.getPoliceEffect() < 700 && totalPop > 20) {
          sendMessage(MicropolisMessage.POLICE_NEED_FUNDING, micropolis);
        }
        break;
      case 63:
        if (micropolis.getTrafficAverage() > 60) {
          sendMessage(MicropolisMessage.HIGH_TRAFFIC, micropolis);
        }
        break;
      default:
        // nothing
    }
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

        if (z != null) {
          sendMessage(z, micropolis);
        }
      }

      micropolis.setCityPopulation(newPop);
    }
  }

  public static void sendMessage(final MicropolisMessage message, final Micropolis micropolis) {
    fireCityMessage(message, null, micropolis);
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
