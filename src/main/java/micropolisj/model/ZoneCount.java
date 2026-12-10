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

  public void setComZoneCount(final int comZoneCount) {
    this.comZoneCount = comZoneCount;
  }

  public int getIndZoneCount() {
    return indZoneCount;
  }

  public void setIndZoneCount(final int indZoneCount) {
    this.indZoneCount = indZoneCount;
  }

  public int getPoweredZoneCount() {
    return poweredZoneCount;
  }

  public void setPoweredZoneCount(final int poweredZoneCount) {
    this.poweredZoneCount = poweredZoneCount;
  }

  public int getUnpoweredZoneCount() {
    return unpoweredZoneCount;
  }

  public void setUnpoweredZoneCount(final int unpoweredZoneCount) {
    this.unpoweredZoneCount = unpoweredZoneCount;
  }

  public int getResZoneCount() {
    return resZoneCount;
  }

  public void setResZoneCount(final int resZoneCount) {
    this.resZoneCount = resZoneCount;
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
}
