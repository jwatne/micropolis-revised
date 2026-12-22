package micropolisj.utilities;

import micropolisj.engine.BudgetNumbers;
import micropolisj.engine.Micropolis;

/** Utility for generating budgets. */
public class BudgetGenerator {
  /** Tax income multiplier, for various difficulty settings. */
  private static final double[] FLevels = {1.4, 1.2, 0.8};

  /** Road/rail maintenance cost multiplier, for various difficulty settings. */
  private static final double[] RLevels = {0.7, 0.9, 1.2};

  /** Annual maintenance cost of each fire station. */
  private static final int FIRE_STATION_MAINTENANCE = 100;

  /** Annual maintenance cost of each police station. */
  private static final int POLICE_STATION_MAINTENANCE = 100;

  /**
   * Calculates the current budget numbers for the specified city.
   *
   * @param micropolis the city for which the budget numbers are calculated.
   */
  public static BudgetNumbers generateBudget(final Micropolis micropolis) {
    final int gameLevel = micropolis.getGameLevel();
    BudgetNumbers b = new BudgetNumbers();
    b.setTaxRate(Math.max(0, micropolis.getCityTax()));
    b.setRoadPercent(Math.max(0.0, micropolis.getRoadPercent()));
    b.setFirePercent(Math.max(0.0, micropolis.getFirePercent()));
    b.setPolicePercent(Math.max(0.0, micropolis.getPolicePercent()));
    b.setTaxIncome(
        (int)
            Math.round(
                micropolis.getLastTotalPop()
                    * micropolis.getLandValueAverage()
                    / 120.0
                    * b.getTaxRate()
                    * FLevels[gameLevel]));
    assert b.getTaxIncome() >= 0;
    b.setRoadRequest(
        (int)
            Math.round(
                (micropolis.getLastRoadTotal() + micropolis.getLastRailTotal() * 2)
                    * RLevels[gameLevel]));
    b.setFireRequest(FIRE_STATION_MAINTENANCE * micropolis.getLastFireStationCount());
    b.setPoliceRequest(POLICE_STATION_MAINTENANCE * micropolis.getLastPoliceCount());
    b.setRoadFunded((int) Math.round(b.getRoadRequest() * b.getRoadPercent()));
    b.setFireFunded((int) Math.round(b.getFireRequest() * b.getFirePercent()));
    b.setPoliceFunded((int) Math.round(b.getPoliceRequest() * b.getPolicePercent()));
    int yumDuckets = micropolis.getBudget().getTotalFunds() + b.getTaxIncome();
    assert yumDuckets >= 0;

    if (yumDuckets >= b.getRoadFunded()) {
      fullyFundRoads(yumDuckets, b);
    } else {
      onlyFundRoads(b, yumDuckets);
    }

    return b;
  }

  /**
   * Spends available funds on roads if total funds available is less than 100% funding for roads.
   * Sets all other budget items to 0% requested.
   *
   * @param b the current projection year's budget.
   * @param yumDuckets total funding for the projection year.
   */
  private static void onlyFundRoads(final BudgetNumbers b, final int yumDuckets) {
    assert b.getRoadRequest() != 0;
    b.setRoadFunded(yumDuckets);
    b.setRoadPercent((double) b.getRoadFunded() / b.getRoadRequest());
    b.setFireFunded(0);
    b.setFirePercent(0.0);
    b.setPoliceFunded(0);
    b.setPolicePercent(0.0);
  }

  /**
   * Fully funds roads, and funds other budget items in order of priority with available funds.
   *
   * @param originalYumDuckets total funding for the projection year, before deducting all requested
   *     expenses.
   * @param b the current projection year's budget.
   */
  private static void fullyFundRoads(final int originalYumDuckets, final BudgetNumbers b) {
    int yumDuckets = originalYumDuckets;
    yumDuckets -= b.getRoadFunded();

    if (yumDuckets >= b.getFireFunded()) {
      yumDuckets -= b.getFireFunded();

      if (yumDuckets < b.getPoliceFunded()) {
        assert b.getPoliceRequest() != 0;
        b.setPoliceFunded(yumDuckets);
        b.setPolicePercent((double) b.getPoliceFunded() / b.getPoliceRequest());
      }
    } else {
      assert b.getFireRequest() != 0;
      b.setFireFunded(yumDuckets);
      b.setFirePercent((double) b.getFireFunded() / b.getFireRequest());
      b.setPoliceFunded(0);
      b.setPolicePercent(0.0);
    }
  }
}
