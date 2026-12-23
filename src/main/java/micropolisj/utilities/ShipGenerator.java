package micropolisj.utilities;

import static micropolisj.engine.Micropolis.*;
import static micropolisj.engine.TileConstants.CHANNEL;

import micropolisj.engine.Micropolis;
import micropolisj.engine.ShipSprite;
import micropolisj.engine.SpriteKind;

/** Utility for generating ships for seaport. */
public class ShipGenerator {
  public static void generateShip(final Micropolis micropolis) {
    int edge = micropolis.getRandom().nextInt(4);

    if (edge == 0) {
      for (int x = 4; x < micropolis.getWidth() - 2; x++) {
        if (micropolis.getTile(x, 0) == CHANNEL) {
          makeShipAt(micropolis, x, 0, NORTH_EDGE);
          return;
        }
      }
    } else if (edge == 1) {
      for (int y = 1; y < micropolis.getHeight() - 2; y++) {
        if (micropolis.getTile(0, y) == CHANNEL) {
          makeShipAt(micropolis, 0, y, EAST_EDGE);
          return;
        }
      }
    } else if (edge == 2) {
      for (int x = 4; x < micropolis.getWidth() - 2; x++) {
        if (micropolis.getTile(x, micropolis.getHeight() - 1) == CHANNEL) {
          makeShipAt(micropolis, x, micropolis.getHeight() - 1, SOUTH_EDGE);
          return;
        }
      }
    } else {
      for (int y = 1; y < micropolis.getHeight() - 2; y++) {
        if (micropolis.getTile(micropolis.getWidth() - 1, y) == CHANNEL) {
          makeShipAt(micropolis, micropolis.getWidth() - 1, y, EAST_EDGE);
          return;
        }
      }
    }
  }

  private static void makeShipAt(final Micropolis micropolis, int xpos, int ypos, int edge) {
    assert !micropolis.hasSprite(SpriteKind.SHI);
    micropolis.getSprites().add(new ShipSprite(micropolis, xpos, ypos, edge));
  }
}
