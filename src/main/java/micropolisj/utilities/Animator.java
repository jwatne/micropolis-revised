package micropolisj.utilities;

import static micropolisj.engine.TileConstants.ALLBITS;
import static micropolisj.engine.TileConstants.LOMASK;

import java.util.List;
import micropolisj.engine.Micropolis;
import micropolisj.engine.Sprite;
import micropolisj.engine.TileSpec;
import micropolisj.engine.Tiles;

/** Utility for animating Micropolis window. */
public class Animator {
  public static void animate(final Micropolis micropolis) {
    int acycle = micropolis.getAcycle();
    acycle = (acycle + 1) % 960;
    micropolis.setAcycle(acycle);

    if (acycle % 2 == 0) {
      Simulator.step(micropolis);
    }

    moveObjects(micropolis);
    animateTiles(micropolis);
  }

  private static void moveObjects(final Micropolis micropolis) {
    final List<Sprite> sprites = micropolis.getSprites();

    for (Sprite sprite : micropolis.allSprites()) {
      sprite.move();

      if (sprite.getFrame() == 0) {
        sprites.remove(sprite);
      }
    }
  }

  private static void animateTiles(final Micropolis micropolis) {
    final char[][] map = micropolis.getMap();

    for (int y = 0; y < map.length; y++) {
      for (int x = 0; x < map[y].length; x++) {
        char tilevalue = map[y][x];
        TileSpec spec = Tiles.get(tilevalue & LOMASK);

        if (spec != null && spec.getAnimNext() != null) {
          int flags = tilevalue & ALLBITS;
          micropolis.setTile(x, y, (char) (spec.getAnimNext().getTileNumber() | flags));
        }
      }
    }
  }
}
