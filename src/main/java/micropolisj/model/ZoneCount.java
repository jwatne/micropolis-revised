package micropolisj.model;

/** Contains counts of Residential, Commercial, Industrial, and Total zones in game. */
public class ZoneCount {
  private int resZoneCount;
  private int comZoneCount;
  private int indZoneCount;
  private int poweredZoneCount;
  private int unpoweredZoneCount;

  public int getComZoneCount() {
    return comZoneCount;
  }

  public int getIndZoneCount() {
    return indZoneCount;
  }

  public int getPoweredZoneCount() {
    return poweredZoneCount;
  }

  public int getUnpoweredZoneCount() {
    return unpoweredZoneCount;
  }

  public int getResZoneCount() {
    return resZoneCount;
  }

  /** Clears all zone counts. */
  public void clearCensus() {
    poweredZoneCount = 0;
    unpoweredZoneCount = 0;
    resZoneCount = 0;
    comZoneCount = 0;
    indZoneCount = 0;
  }

  /**
   * Returns total count of residential, commercial, and industrial zones.
   *
   * @return total count of residential, commercial, and industrial zones.
   */
  public int getTotalZoneCount() {
    return resZoneCount + comZoneCount + indZoneCount;
  }

  /**
   * Returns total powered + unpowered zones.
   *
   * @return total powered + unpowered zones.
   */
  public int getTotalUnpoweredAndPoweredZoneCount() {
    return unpoweredZoneCount + poweredZoneCount;
  }

  public void incrementComZoneCount() {
    comZoneCount++;
  }

  public void incrementResZoneCount() {
    resZoneCount++;
  }

  public void incrementIndZoneCount() {
    indZoneCount++;
  }

  public void incrementPoweredZoneCount() {
    poweredZoneCount++;
  }

  public void incrementUnpoweredZoneCount() {
    unpoweredZoneCount++;
  }
}
