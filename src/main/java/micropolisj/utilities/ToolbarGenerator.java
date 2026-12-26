package micropolisj.utilities;

import static micropolisj.gui.MainWindow.STRINGS;

import java.awt.*;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import javax.swing.*;
import micropolisj.engine.MicropolisTool;
import micropolisj.gui.MainWindow;

/** Utility for generating the toolbar for the application window. */
public class ToolbarGenerator {
  private static JLabel currentToolLbl;
  private static JLabel currentToolCostLbl;

  public static JToolBar makeToolbar(final MainWindow window) {
    window.setToolButtons(new EnumMap<>(MicropolisTool.class));
    final JToolBar toolBar =
        new JToolBar(STRINGS.getString("main.tools_caption"), SwingConstants.VERTICAL);
    toolBar.setFloatable(false);
    toolBar.setRollover(false);
    JPanel gridBox = new JPanel(new GridBagLayout());
    toolBar.add(gridBox);
    GridBagConstraints constraints = new GridBagConstraints();
    constraints.gridx = constraints.gridy = 0;
    constraints.anchor = GridBagConstraints.PAGE_START;
    constraints.insets = new Insets(8, 0, 0, 0);
    currentToolLbl = new JLabel(" ");
    gridBox.add(currentToolLbl, constraints);
    constraints.gridy = 1;
    constraints.insets = new Insets(0, 0, 12, 0);
    currentToolCostLbl = new JLabel(" ");
    gridBox.add(currentToolCostLbl, constraints);
    addFirstSetOfButtons(window, constraints, gridBox);
    addTransportationButtons(window, constraints, gridBox);
    addZoneButtons(window, constraints, gridBox);
    addFireAndPoliceButtons(window, constraints, gridBox);
    addPowerButtons(window, constraints, gridBox);
    addStadiumAndSeaportButtons(window, constraints, gridBox);
    addAirportToolButton(constraints, gridBox, window);
    // add glue to make all elements align toward top
    addJLabelToMakeAllElementsAlignTowardTop(constraints, gridBox);
    return toolBar;
  }

  private static void addFirstSetOfButtons(
      final MainWindow window, final GridBagConstraints constraints, final JPanel gridBox) {
    constraints.gridy++;
    constraints.fill = GridBagConstraints.NONE;
    constraints.weightx = 1.0;
    constraints.insets = new Insets(0, 0, 0, 0);
    Box b0 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b0, constraints);
    b0.add(makeToolBtn(window, MicropolisTool.BULLDOZER));
    b0.add(makeToolBtn(window, MicropolisTool.WIRE));
    b0.add(makeToolBtn(window, MicropolisTool.PARK));
  }

  private static void addTransportationButtons(
      final MainWindow window, final GridBagConstraints constraints, final JPanel gridBox) {
    constraints.gridy++;
    Box b1 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b1, constraints);
    b1.add(makeToolBtn(window, MicropolisTool.ROADS));
    b1.add(makeToolBtn(window, MicropolisTool.RAIL));
  }

  private static void addZoneButtons(
      final MainWindow window, final GridBagConstraints constraints, final JPanel gridBox) {
    constraints.gridy++;
    Box b2 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b2, constraints);
    b2.add(makeToolBtn(window, MicropolisTool.RESIDENTIAL));
    b2.add(makeToolBtn(window, MicropolisTool.COMMERCIAL));
    b2.add(makeToolBtn(window, MicropolisTool.INDUSTRIAL));
  }

  private static void addFireAndPoliceButtons(
      final MainWindow window, final GridBagConstraints constraints, final JPanel gridBox) {
    constraints.gridy++;
    Box b3 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b3, constraints);
    b3.add(makeToolBtn(window, MicropolisTool.FIRE));
    b3.add(makeToolBtn(window, MicropolisTool.QUERY));
    b3.add(makeToolBtn(window, MicropolisTool.POLICE));
  }

  private static void addPowerButtons(
      final MainWindow window, final GridBagConstraints constraints, final JPanel gridBox) {
    constraints.gridy++;
    Box b4 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b4, constraints);
    b4.add(makeToolBtn(window, MicropolisTool.POWERPLANT));
    b4.add(makeToolBtn(window, MicropolisTool.NUCLEAR));
  }

  private static void addStadiumAndSeaportButtons(
      final MainWindow window, final GridBagConstraints constraints, final JPanel gridBox) {
    constraints.gridy++;
    Box b5 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b5, constraints);
    b5.add(makeToolBtn(window, MicropolisTool.STADIUM));
    b5.add(makeToolBtn(window, MicropolisTool.SEAPORT));
  }

  private static void addAirportToolButton(
      final GridBagConstraints constraints,
      final JPanel gridBox,
      final MainWindow window) {
    constraints.gridy++;
    Box b6 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b6, constraints);
    b6.add(makeToolBtn(window, MicropolisTool.AIRPORT));
  }

  private static void addJLabelToMakeAllElementsAlignTowardTop(
      final GridBagConstraints constraints, final JPanel gridBox) {
    constraints.gridy++;
    constraints.weighty = 1.0;
    gridBox.add(new JLabel(), constraints);
  }

  private static JToggleButton makeToolBtn(final MainWindow window, final MicropolisTool tool) {
    final String iconName =
        STRINGS.containsKey("tool." + tool.name() + ".icon")
            ? STRINGS.getString("tool." + tool.name() + ".icon")
            : "/graphics/tools/" + tool.name().toLowerCase(Locale.ENGLISH) + ".png";
    final String iconSelectedName =
        STRINGS.containsKey("tool." + tool.name() + ".selected_icon")
            ? STRINGS.getString("tool." + tool.name() + ".selected_icon")
            : iconName;
    final String tipText =
        STRINGS.containsKey("tool." + tool.name() + ".tip")
            ? STRINGS.getString("tool." + tool.name() + ".tip")
            : tool.name();
    final JToggleButton btn = new JToggleButton();
    btn.setIcon(new ImageIcon(Objects.requireNonNull(MainWindow.class.getResource(iconName))));
    btn.setSelectedIcon(
        new ImageIcon(Objects.requireNonNull(MainWindow.class.getResource(iconSelectedName))));
    btn.setToolTipText(tipText);
    btn.setMargin(new Insets(0, 0, 0, 0));
    btn.setBorderPainted(false);
    btn.addActionListener(_ -> selectTool(window, tool));
    window.getToolButtons().put(tool, btn);
    return btn;
  }

  private static void selectTool(final MainWindow window, final MicropolisTool newTool) {
    final Map<MicropolisTool, JToggleButton> toolButtons = window.getToolButtons();
    toolButtons.get(newTool).setSelected(true);
    MicropolisTool currentTool = window.getCurrentTool();

    if (newTool == currentTool) {
      return;
    }

    if (currentTool != null) {
      toolButtons.get(currentTool).setSelected(false);
    }

    currentTool = newTool;
    window.setCurrentTool(currentTool);
    currentToolLbl.setText(
        STRINGS.containsKey("tool." + currentTool.name() + ".name")
            ? STRINGS.getString("tool." + currentTool.name() + ".name")
            : currentTool.name());
    final int cost = currentTool.getCost();
    currentToolCostLbl.setText(cost != 0 ? MainWindow.formatFunds(cost) : " ");
  }
}
