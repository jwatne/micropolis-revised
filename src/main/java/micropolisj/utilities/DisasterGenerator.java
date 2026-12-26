package micropolisj.utilities;

import static micropolisj.engine.TileConstants.*;
import static micropolisj.engine.TileConstants.FLOOD;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import micropolisj.engine.*;

/** Utility for generating various disasters. */
public class DisasterGenerator {
  public static void makeEarthquake(final Micropolis micropolis) {
    final int centerMassX = micropolis.getCenterMassX();
    final int centerMassY = micropolis.getCenterMassY();
    micropolis.makeSound(centerMassX, centerMassY, Sound.EXPLOSION_LOW);
    fireEarthquakeStarted(micropolis);
    MessageUtilities.sendMessageAt(
        MicropolisMessage.EARTHQUAKE_REPORT, centerMassX, centerMassY, micropolis);
    final Random random = micropolis.getRandom();
    final int time = random.nextInt(701) + 300;

    for (int z = 0; z < time; z++) {
      int x = random.nextInt(micropolis.getWidth());
      int y = random.nextInt(micropolis.getHeight());
      assert micropolis.testBounds(x, y);

      if (isVulnerable(micropolis.getTile(x, y))) {
        if (random.nextInt(4) == 0) {
          micropolis.setTile(x, y, (char) (FIRE + random.nextInt(8)));
        } else {
          micropolis.setTile(x, y, (char) (RUBBLE + random.nextInt(4)));
        }
      }
    }
  }

  public static void setFire(final Micropolis micropolis) {
    final Random random = micropolis.getRandom();
    final int x = random.nextInt(micropolis.getWidth());
    final int y = random.nextInt(micropolis.getHeight());
    final int t = micropolis.getTile(x, y);

    if (isArsonable(t)) {
      micropolis.setTile(x, y, (char) (FIRE + random.nextInt(8)));
      MessageUtilities.sendMessageAt(MicropolisMessage.FIRE_REPORT, x, y, micropolis);
    }
  }

  public static void makeFire(final Micropolis micropolis) {
    final Random random = micropolis.getRandom();
    final int width = micropolis.getWidth();
    final int height = micropolis.getHeight();

    // forty attempts at finding place to start fire
    for (int t = 0; t < 40; t++) {
      int x = random.nextInt(width);
      int y = random.nextInt(height);
      int tile = micropolis.getTile(x, y);

      if (!isZoneCenter(tile) && isCombustible(tile)) {
        if (tile > 21 && tile < LASTZONE) {
          micropolis.setTile(x, y, (char) (FIRE + random.nextInt(8)));
          MessageUtilities.sendMessageAt(MicropolisMessage.FIRE_REPORT, x, y, micropolis);
          return;
        }
      }
    }
  }

  /**
   * Force a meltdown to occur.
   *
   * @return true if a meltdown was initiated.
   */
  public static boolean makeMeltdown(final Micropolis micropolis) {
    final char[][] map = micropolis.getMap();
    final List<CityLocation> candidates = new ArrayList<>();

    for (int y = 0; y < map.length; y++) {
      for (int x = 0; x < map[y].length; x++) {
        if (micropolis.getTile(x, y) == NUCLEAR) {
          candidates.add(new CityLocation(x, y));
        }
      }
    }

    if (candidates.isEmpty()) {
      // tell caller that no nuclear plants were found
      return false;
    }

    int i = micropolis.getRandom().nextInt(candidates.size());
    final CityLocation p = candidates.get(i);
    doMeltdown(micropolis, p.getX(), p.getY());
    return true;
  }

  public static void doMeltdown(final Micropolis micropolis, final int xpos, final int ypos) {
    micropolis.makeExplosion(xpos - 1, ypos - 1);
    micropolis.makeExplosion(xpos - 1, ypos + 2);
    micropolis.makeExplosion(xpos + 2, ypos - 1);
    micropolis.makeExplosion(xpos + 2, ypos + 2);
    final Random random = micropolis.getRandom();

    for (int x = xpos - 1; x < xpos + 3; x++) {
      for (int y = ypos - 1; y < ypos + 3; y++) {
        micropolis.setTile(x, y, (char) (FIRE + random.nextInt(4)));
      }
    }

    final char[][] map = micropolis.getMap();

    for (int z = 0; z < 200; z++) {
      int x = xpos - 20 + random.nextInt(41);
      int y = ypos - 15 + random.nextInt(31);

      if (!micropolis.testBounds(x, y)) continue;

      int t = map[y][x];

      if (isZoneCenter(t)) {
        continue;
      }

      if (isCombustible(t) || t == DIRT) {
        micropolis.setTile(x, y, RADTILE);
      }
    }

    MessageUtilities.sendMessageAt(MicropolisMessage.MELTDOWN_REPORT, xpos, ypos, micropolis);
  }

  public static void makeMonster(final Micropolis micropolis) {
    MonsterSprite monster = (MonsterSprite) micropolis.getSprite(SpriteKind.GOD);

    if (monster != null) {
      // already have a monster in town
      monster.setSoundCount(1);
      monster.setCount(1000);
      monster.setFlag(false);
      monster.setDestX(micropolis.getPollutionMaxLocationX());
      monster.setDestY(micropolis.getPollutionMaxLocationY());
      return;
    }

    final Random random = micropolis.getRandom();
    final int width = micropolis.getWidth();
    final int xBound = width - 19;
    final int height = micropolis.getHeight();
    final int yBound = height - 9;

    // try to find a suitable starting spot for monster
    for (int i = 0; i < 300; i++) {
      int x = random.nextInt(xBound) + 10;
      int y = random.nextInt(yBound) + 5;
      int t = micropolis.getTile(x, y);

      if (t == RIVER) {
        makeMonsterAt(micropolis, x, y);
        return;
      }
    }

    // no "nice" location found, just start in center of map then
    makeMonsterAt(micropolis, width / 2, height / 2);
  }

  public static void makeTornado(final Micropolis micropolis) {
    TornadoSprite tornado = (TornadoSprite) micropolis.getSprite(SpriteKind.TOR);

    if (tornado != null) {
      // already have a tornado, so extend the length of the
      // existing tornado
      tornado.setCount(200);
      return;
    }

    // NOTE - this is not exactly like the original code
    final Random random = micropolis.getRandom();
    int xpos = random.nextInt(micropolis.getWidth() - 19) + 10;
    int ypos = random.nextInt(micropolis.getHeight() - 19) + 10;
    micropolis.getSprites().add(new TornadoSprite(micropolis, xpos, ypos));
    MessageUtilities.sendMessageAt(MicropolisMessage.TORNADO_REPORT, xpos, ypos, micropolis);
  }

  public static void makeFlood(final Micropolis micropolis) {
    final Random random = micropolis.getRandom();
    final int width = micropolis.getWidth();
    final int height = micropolis.getHeight();

    for (int z = 0; z < 300; z++) {
      int x = random.nextInt(width);
      int y = random.nextInt(height);
      int tile = micropolis.getTile(x, y);

      if (isRiverEdge(tile)) {
        if (checkForFloodableTiles(micropolis, x, y)) return;
      }
    }
  }

  private static boolean checkForFloodableTiles(Micropolis micropolis, int x, int y) {
    final int[] dx = {0, 1, 0, -1};
    final int[] dy = {-1, 0, 1, 0};
    final char[][] map = micropolis.getMap();

    for (int t = 0; t < 4; t++) {
      int xx = x + dx[t];
      int yy = y + dy[t];

      if (micropolis.testBounds(xx, yy)) {
        int c = map[yy][xx];

        if (isFloodable(c)) {
          micropolis.setTile(xx, yy, FLOOD);
          micropolis.setFloodCnt(30);
          MessageUtilities.sendMessageAt(MicropolisMessage.FLOOD_REPORT, xx, yy, micropolis);
          return true;
        }
      }
    }

    return false;
  }

  private static void fireEarthquakeStarted(final Micropolis micropolis) {
    for (EarthquakeListener l : micropolis.getEarthquakeListeners()) {
      l.earthquakeStarted();
    }
  }

  private static void makeMonsterAt(final Micropolis micropolis, final int xpos, final int ypos) {
    assert !micropolis.hasSprite(SpriteKind.GOD);
    micropolis.getSprites().add(new MonsterSprite(micropolis, xpos, ypos));
    MessageUtilities.sendMessageAt(MicropolisMessage.MONSTER_REPORT, xpos, ypos, micropolis);
  }
}
