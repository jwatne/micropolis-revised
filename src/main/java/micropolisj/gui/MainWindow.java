// This file is part of MicropolisJ.
// Copyright (C) 2013 Jason Long
// Portions Copyright (C) 1989-2007 Electronic Arts Inc.
//
// MicropolisJ is free software; you can redistribute it and/or modify
// it under the terms of the GNU GPLv3, with additional terms.
// See the README file, included in this distribution, for details.

package micropolisj.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URL;
import java.text.MessageFormat;
import java.text.NumberFormat;
import java.util.*;
import java.util.prefs.Preferences;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import micropolisj.engine.CityListener;
import micropolisj.engine.CityLocation;
import micropolisj.engine.CityRect;
import micropolisj.engine.EarthquakeListener;
import micropolisj.engine.GameLevel;
import micropolisj.engine.MapState;
import micropolisj.engine.Micropolis;
import micropolisj.engine.MicropolisMessage;
import micropolisj.engine.MicropolisTool;
import micropolisj.engine.Sound;
import micropolisj.engine.Speed;
import micropolisj.engine.ToolResult;
import micropolisj.engine.ToolStroke;
import micropolisj.engine.ZoneStatus;
import micropolisj.utilities.Animator;
import micropolisj.utilities.CitySaver;
import micropolisj.utilities.MenuGenerator;

public class MainWindow extends JFrame implements CityListener, EarthquakeListener {
  public static final ResourceBundle STRINGS = ResourceBundle.getBundle("strings.GuiStrings");
  public static final String EXTENSION = "cty";
  public static final ImageIcon APP_ICON =
      new ImageIcon(Objects.requireNonNull(MainWindow.class.getResource("/micropolism.png")));
  private static final String PRODUCT_NAME = STRINGS.getString("PRODUCT");
  public static final String SOUNDS_PREF = "enable_sounds";

  private final MicropolisDrawingArea drawingArea;
  private final JScrollPane drawingAreaScroll;
  private final DemandIndicator demandInd;
  private final MessagesPane messagesPane;
  private final JLabel mapLegendLbl;
  private final OverlayMapView mapView;
  private final NotificationPane notificationPane;
  private final EvaluationPane evaluationPane;
  private final GraphsPane graphsPane;
  private final Map<MapState, JMenuItem> mapStateMenuItems = new EnumMap<>(MapState.class);
  private File currentFile;
  private Micropolis engine;
  private JLabel dateLbl;
  private JLabel fundsLbl;
  private JLabel popLbl;
  private JLabel currentToolLbl;
  private JLabel currentToolCostLbl;
  private Map<MicropolisTool, JToggleButton> toolButtons;
  private MicropolisTool currentTool;
  private boolean doSounds;
  private boolean dirty1; // indicates if a tool was successfully applied since last save
  private boolean dirty2; // indicates if simulator took a step since last save
  private long lastSavedTime; // real-time clock of when file was last saved
  private boolean autoBudgetPending;
  private JMenuItem autoBudgetMenuItem;
  private JMenuItem autoBulldozeMenuItem;
  private JMenuItem disastersMenuItem;
  private JMenuItem soundsMenuItem;
  private Map<Speed, JMenuItem> priorityMenuItems;
  private Map<Integer, JMenuItem> difficultyMenuItems;
  // used when a tool is being pressed
  private ToolStroke toolStroke;
  // where the tool was last applied during the current drag
  private int lastX;
  private int lastY;
  private Timer simTimer;
  private Timer shakeTimer;
  private EarthquakeStepper currentEarthquake;

  public MainWindow() {
    this(new Micropolis());
  }

  private MainWindow(Micropolis engine) {
    setIconImage(APP_ICON.getImage());

    this.engine = engine;

    JPanel mainArea = new JPanel(new BorderLayout());
    add(mainArea, BorderLayout.CENTER);

    drawingArea = new MicropolisDrawingArea(engine);
    drawingAreaScroll = new JScrollPane(drawingArea);
    mainArea.add(drawingAreaScroll);

    MenuGenerator.makeMenu(this);
    JToolBar tb = makeToolbar();
    mainArea.add(tb, BorderLayout.LINE_START);

    Box evalGraphsBox = new Box(BoxLayout.PAGE_AXIS);
    mainArea.add(evalGraphsBox, BorderLayout.PAGE_END);

    graphsPane = new GraphsPane(engine);
    graphsPane.setVisible(false);
    evalGraphsBox.add(graphsPane);

    evaluationPane = new EvaluationPane(engine);
    evaluationPane.setVisible(false);
    evalGraphsBox.add(evaluationPane, BorderLayout.PAGE_END);

    JPanel leftPane = new JPanel(new GridBagLayout());
    add(leftPane, BorderLayout.LINE_START);

    GridBagConstraints constraints = new GridBagConstraints();
    constraints.gridx = constraints.gridy = 0;
    constraints.anchor = GridBagConstraints.LAST_LINE_START;
    constraints.insets = new Insets(4, 4, 4, 4);
    constraints.weightx = 1.0;

    demandInd = new DemandIndicator();
    leftPane.add(demandInd, constraints);

    constraints.gridx = 1;
    constraints.weightx = 0.0;
    constraints.fill = GridBagConstraints.BOTH;
    constraints.insets = new Insets(4, 20, 4, 4);

    leftPane.add(makeDateFunds(), constraints);

    constraints.gridx = 0;
    constraints.gridy = 1;
    constraints.gridwidth = 2;
    constraints.weighty = 0.0;
    constraints.anchor = GridBagConstraints.PAGE_START;
    constraints.insets = new Insets(0, 0, 0, 0);

    JPanel mapViewContainer = new JPanel(new BorderLayout());
    mapViewContainer.setBorder(BorderFactory.createLineBorder(Color.BLACK));
    leftPane.add(mapViewContainer, constraints);

    JMenuBar mapMenu = new JMenuBar();
    mapViewContainer.add(mapMenu, BorderLayout.PAGE_START);

    JMenu zonesMenu = new JMenu(STRINGS.getString("menu.zones"));
    setupMenuKeys(zonesMenu, "menu.zones");
    mapMenu.add(zonesMenu);

    zonesMenu.add(makeMapStateMenuItem("menu.zones.ALL", MapState.ALL));
    zonesMenu.add(makeMapStateMenuItem("menu.zones.RESIDENTIAL", MapState.RESIDENTIAL));
    zonesMenu.add(makeMapStateMenuItem("menu.zones.COMMERCIAL", MapState.COMMERCIAL));
    zonesMenu.add(makeMapStateMenuItem("menu.zones.INDUSTRIAL", MapState.INDUSTRIAL));
    zonesMenu.add(makeMapStateMenuItem("menu.zones.TRANSPORT", MapState.TRANSPORT));

    JMenu overlaysMenu = new JMenu(STRINGS.getString("menu.overlays"));
    setupMenuKeys(overlaysMenu, "menu.overlays");
    mapMenu.add(overlaysMenu);

    overlaysMenu.add(makeMapStateMenuItem("menu.overlays.POPDEN_OVERLAY", MapState.POPDEN_OVERLAY));
    overlaysMenu.add(
        makeMapStateMenuItem("menu.overlays.GROWTHRATE_OVERLAY", MapState.GROWTHRATE_OVERLAY));
    overlaysMenu.add(
        makeMapStateMenuItem("menu.overlays.LANDVALUE_OVERLAY", MapState.LANDVALUE_OVERLAY));
    overlaysMenu.add(makeMapStateMenuItem("menu.overlays.CRIME_OVERLAY", MapState.CRIME_OVERLAY));
    overlaysMenu.add(
        makeMapStateMenuItem("menu.overlays.POLLUTE_OVERLAY", MapState.POLLUTE_OVERLAY));
    overlaysMenu.add(
        makeMapStateMenuItem("menu.overlays.TRAFFIC_OVERLAY", MapState.TRAFFIC_OVERLAY));
    overlaysMenu.add(makeMapStateMenuItem("menu.overlays.POWER_OVERLAY", MapState.POWER_OVERLAY));
    overlaysMenu.add(makeMapStateMenuItem("menu.overlays.FIRE_OVERLAY", MapState.FIRE_OVERLAY));
    overlaysMenu.add(makeMapStateMenuItem("menu.overlays.POLICE_OVERLAY", MapState.POLICE_OVERLAY));

    mapMenu.add(Box.createHorizontalGlue());
    mapLegendLbl = new JLabel();
    mapMenu.add(mapLegendLbl);

    mapView = new OverlayMapView(engine);
    mapView.connectView(drawingArea, drawingAreaScroll);
    mapViewContainer.add(mapView, BorderLayout.CENTER);

    setMapState(MapState.ALL);

    constraints.gridx = 0;
    constraints.gridy = 2;
    constraints.gridwidth = 2;
    constraints.weighty = 1.0;
    constraints.fill = GridBagConstraints.BOTH;
    constraints.insets = new Insets(0, 0, 0, 0);

    messagesPane = new MessagesPane();
    JScrollPane scroll2 = new JScrollPane(messagesPane);
    scroll2.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
    scroll2.setPreferredSize(new Dimension(0, 0));
    scroll2.setMinimumSize(new Dimension(0, 0));
    leftPane.add(scroll2, constraints);

    constraints.gridy = 3;
    constraints.weighty = 0.0;
    notificationPane = new NotificationPane(engine);
    leftPane.add(notificationPane, constraints);

    pack();
    setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
    setLocationRelativeTo(null);

    InputMap inputMap =
        ((JComponent) getContentPane()).getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
    inputMap.put(KeyStroke.getKeyStroke("ADD"), "zoomIn");
    inputMap.put(KeyStroke.getKeyStroke("shift EQUALS"), "zoomIn");
    inputMap.put(KeyStroke.getKeyStroke("SUBTRACT"), "zoomOut");
    inputMap.put(KeyStroke.getKeyStroke("MINUS"), "zoomOut");
    inputMap.put(KeyStroke.getKeyStroke("ESCAPE"), "escape");

    ActionMap actionMap = ((JComponent) getContentPane()).getActionMap();
    actionMap.put("zoomIn", new ZoomInAction());
    actionMap.put("zoomOut", new ZoomOutAction());
    actionMap.put("escape", new EscapeAction());

    MouseAdapter mouse = new DrawingAreaMouseAdapter();
    drawingArea.addMouseListener(mouse);
    drawingArea.addMouseMotionListener(mouse);
    drawingArea.addMouseWheelListener(mouse);

    addWindowListener(new MainWindowAdapter());

    Preferences prefs = Preferences.userNodeForPackage(MainWindow.class);
    doSounds = prefs.getBoolean(SOUNDS_PREF, true);

    // start things up
    mapView.setEngine(engine);
    engine.addListener(this);
    engine.addEarthquakeListener(this);
    reloadFunds();
    reloadOptions();
    startTimer();
    makeClean();
  }

  /**
   * Sets up keys for menus.
   *
   * @param menu the menu to which the prefix is added.
   * @param prefix the mnemonic for the menu entry.
   */
  public static void setupMenuKeys(JMenu menu, String prefix) {
    if (STRINGS.containsKey(prefix + ".key")) {
      String mnemonic = STRINGS.getString(prefix + ".key");
      menu.setMnemonic(KeyStroke.getKeyStroke(mnemonic).getKeyCode());
    }
  }

  /**
   * Sets up mnemonic keys for items on menus.
   *
   * @param menuItem the menu item to which the mnemonic is assigned.
   * @param prefix the mnemonic for the menu item.
   */
  public static void setupMenuItemKeys(JMenuItem menuItem, String prefix) {
    if (STRINGS.containsKey(prefix + ".key")) {
      String mnemonic = STRINGS.getString(prefix + ".key");
      menuItem.setMnemonic(KeyStroke.getKeyStroke(mnemonic).getKeyCode());
    }
    if (STRINGS.containsKey(prefix + ".shortcut")) {
      String shortcut = STRINGS.getString(prefix + ".shortcut");
      menuItem.setAccelerator(KeyStroke.getKeyStroke(shortcut));
    }
  }

  static String formatFunds(int funds) {
    return MessageFormat.format(STRINGS.getString("funds"), funds);
  }

  static String formatGameDate(int cityTime) {
    Calendar c = Calendar.getInstance();
    //noinspection MagicConstant
    c.set(1900 + cityTime / 48, (cityTime % 48) / 4, cityTime % 4 * 7 + 1);

    return MessageFormat.format(STRINGS.getString("citytime"), c.getTime());
  }

  public void setDifficultyMenuItems(final Map<Integer, JMenuItem> difficultyMenuItems) {
    this.difficultyMenuItems = difficultyMenuItems;
  }

  public void setAutoBudgetMenuItem(final JMenuItem autoBudgetMenuItem) {
    this.autoBudgetMenuItem = autoBudgetMenuItem;
  }

  public void setAutoBulldozeMenuItem(final JMenuItem autoBulldozeMenuItem) {
    this.autoBulldozeMenuItem = autoBulldozeMenuItem;
  }

  public void setDisastersMenuItem(final JMenuItem disastersMenuItem) {
    this.disastersMenuItem = disastersMenuItem;
  }

  public void setSoundsMenuItem(final JMenuItem soundsMenuItem) {
    this.soundsMenuItem = soundsMenuItem;
  }

  public void setPriorityMenuItems(final Map<Speed, JMenuItem> priorityMenuItems) {
    this.priorityMenuItems = priorityMenuItems;
  }

  public void setDirty1(final boolean dirty1) {
    this.dirty1 = dirty1;
  }

  public boolean isDoSounds() {
    return doSounds;
  }

  public void setDoSounds(final boolean doSounds) {
    this.doSounds = doSounds;
  }

  public MessagesPane getMessagesPane() {
    return messagesPane;
  }

  public EvaluationPane getEvaluationPane() {
    return evaluationPane;
  }

  public GraphsPane getGraphsPane() {
    return graphsPane;
  }

  public Micropolis getEngine() {
    return engine;
  }

  public void setEngine(final Micropolis newEngine) {
    if (engine != null) { // old engine
      engine.removeListener(this);
      engine.removeEarthquakeListener(this);
    }

    engine = newEngine;

    if (engine != null) { // new engine
      engine.addListener(this);
      engine.addEarthquakeListener(this);
    }

    boolean timerEnabled = isTimerActive();
    if (timerEnabled) {
      stopTimer();
    }
    stopEarthquake();

    drawingArea.setEngine(engine);
    mapView.setEngine(engine); // must change mapView after drawingArea
    evaluationPane.setEngine(engine);
    demandInd.setEngine(engine);
    graphsPane.setEngine(engine);
    reloadFunds();
    reloadOptions();
    notificationPane.setVisible(false);

    if (timerEnabled) {
      startTimer();
    }
  }

  private boolean needsSaved() {
    if (dirty1) // player has built something since last save
    {
      return true;
    }

    if (!dirty2) // no simulator ticks since last save
    {
      return false;
    }

    // simulation time has passed since last save, but the player
    // hasn't done anything. Whether we need to prompt for save
    // will depend on how much real time has elapsed.
    // The threshold is 30 seconds.

    return System.currentTimeMillis() - lastSavedTime > 30000L;
  }

  public boolean maybeSaveCity() {
    if (needsSaved()) {
      boolean timerEnabled = isTimerActive();
      if (timerEnabled) {
        stopTimer();
      }

      try {
        int rv =
            JOptionPane.showConfirmDialog(
                this,
                STRINGS.getString("main.save_query"),
                PRODUCT_NAME,
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (rv == JOptionPane.CANCEL_OPTION) return false;

        if (rv == JOptionPane.YES_OPTION) {
          if (!onSaveCityClicked()) {
            // canceled save dialog
            return false;
          }
        }
      } finally {
        if (timerEnabled) {
          startTimer();
        }
      }
    }
    return true;
  }

  public void closeWindow() {
    if (maybeSaveCity()) {
      dispose();
    }
  }

  private JComponent makeDateFunds() {
    JPanel pane = new JPanel(new GridBagLayout());
    GridBagConstraints c0 = new GridBagConstraints();
    GridBagConstraints c1 = new GridBagConstraints();

    c0.gridx = 0;
    c1.gridx = 1;
    c0.gridy = c1.gridy = 0;
    c0.weightx = 1.0;
    c0.weighty = c1.weighty = 1.0;
    c0.anchor = GridBagConstraints.LINE_START;
    c1.anchor = GridBagConstraints.LINE_END;

    pane.add(new JLabel(STRINGS.getString("main.date_label")), c0);
    dateLbl = new JLabel();
    pane.add(dateLbl, c1);

    c0.gridy = c1.gridy = 1;

    pane.add(new JLabel(STRINGS.getString("main.funds_label")), c0);
    fundsLbl = new JLabel();
    pane.add(fundsLbl, c1);

    c0.gridy = c1.gridy = 2;

    pane.add(new JLabel(STRINGS.getString("main.population_label")), c0);
    popLbl = new JLabel();
    pane.add(popLbl, c1);

    return pane;
  }

  public void makeClean() {
    dirty1 = false;
    dirty2 = false;
    lastSavedTime = System.currentTimeMillis();
    if (currentFile != null) {
      String fileName = currentFile.getName();
      if (fileName.endsWith("." + EXTENSION)) {
        fileName = fileName.substring(0, fileName.length() - 1 - EXTENSION.length());
      }
      setTitle(MessageFormat.format(STRINGS.getString("main.caption_named_city"), fileName));
    } else {
      setTitle(STRINGS.getString("main.caption_unnamed_city"));
    }
  }

  private boolean onSaveCityClicked() {
    if (currentFile == null) {
      return onSaveCityAsClicked();
    }

    try {
      CitySaver.save(engine, currentFile);
      makeClean();
      return true;
    } catch (IOException e) {
      e.printStackTrace(System.err);
      JOptionPane.showMessageDialog(
          this, e, STRINGS.getString("main.error_caption"), JOptionPane.ERROR_MESSAGE);
      return false;
    }
  }

  private boolean onSaveCityAsClicked() {
    boolean timerEnabled = isTimerActive();
    if (timerEnabled) {
      stopTimer();
    }
    try {
      JFileChooser fc = new JFileChooser();
      FileNameExtensionFilter filter1 =
          new FileNameExtensionFilter(STRINGS.getString("cty_file"), EXTENSION);
      fc.setFileFilter(filter1);
      int rv = fc.showSaveDialog(this);
      if (rv == JFileChooser.APPROVE_OPTION) {
        currentFile = fc.getSelectedFile();
        if (!currentFile.getName().endsWith("." + EXTENSION)) {
          currentFile = new File(currentFile.getPath() + "." + EXTENSION);
        }

        CitySaver.save(engine, currentFile);
        makeClean();
        return true;
      }
    } catch (Exception e) {
      e.printStackTrace(System.err);
      JOptionPane.showMessageDialog(
          this, e, STRINGS.getString("main.error_caption"), JOptionPane.ERROR_MESSAGE);
    } finally {
      if (timerEnabled) {
        startTimer();
      }
    }
    return false;
  }

  private JToggleButton makeToolBtn(MicropolisTool tool) {
    String iconName =
        STRINGS.containsKey("tool." + tool.name() + ".icon")
            ? STRINGS.getString("tool." + tool.name() + ".icon")
            : "/graphics/tools/" + tool.name().toLowerCase(Locale.ENGLISH) + ".png";
    String iconSelectedName =
        STRINGS.containsKey("tool." + tool.name() + ".selected_icon")
            ? STRINGS.getString("tool." + tool.name() + ".selected_icon")
            : iconName;
    String tipText =
        STRINGS.containsKey("tool." + tool.name() + ".tip")
            ? STRINGS.getString("tool." + tool.name() + ".tip")
            : tool.name();

    JToggleButton btn = new JToggleButton();
    btn.setIcon(new ImageIcon(Objects.requireNonNull(MainWindow.class.getResource(iconName))));
    btn.setSelectedIcon(
        new ImageIcon(Objects.requireNonNull(MainWindow.class.getResource(iconSelectedName))));
    btn.setToolTipText(tipText);
    btn.setMargin(new Insets(0, 0, 0, 0));
    btn.setBorderPainted(false);
    btn.addActionListener(_ -> selectTool(tool));
    toolButtons.put(tool, btn);
    return btn;
  }

  private JToolBar makeToolbar() {
    toolButtons = new EnumMap<>(MicropolisTool.class);

    JToolBar toolBar =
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

    constraints.gridy++;
    constraints.fill = GridBagConstraints.NONE;
    constraints.weightx = 1.0;
    constraints.insets = new Insets(0, 0, 0, 0);
    Box b0 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b0, constraints);

    b0.add(makeToolBtn(MicropolisTool.BULLDOZER));
    b0.add(makeToolBtn(MicropolisTool.WIRE));
    b0.add(makeToolBtn(MicropolisTool.PARK));

    constraints.gridy++;
    Box b1 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b1, constraints);

    b1.add(makeToolBtn(MicropolisTool.ROADS));
    b1.add(makeToolBtn(MicropolisTool.RAIL));

    constraints.gridy++;
    Box b2 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b2, constraints);

    b2.add(makeToolBtn(MicropolisTool.RESIDENTIAL));
    b2.add(makeToolBtn(MicropolisTool.COMMERCIAL));
    b2.add(makeToolBtn(MicropolisTool.INDUSTRIAL));

    constraints.gridy++;
    Box b3 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b3, constraints);

    b3.add(makeToolBtn(MicropolisTool.FIRE));
    b3.add(makeToolBtn(MicropolisTool.QUERY));
    b3.add(makeToolBtn(MicropolisTool.POLICE));

    constraints.gridy++;
    Box b4 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b4, constraints);

    b4.add(makeToolBtn(MicropolisTool.POWERPLANT));
    b4.add(makeToolBtn(MicropolisTool.NUCLEAR));

    constraints.gridy++;
    Box b5 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b5, constraints);

    b5.add(makeToolBtn(MicropolisTool.STADIUM));
    b5.add(makeToolBtn(MicropolisTool.SEAPORT));

    constraints.gridy++;
    Box b6 = new Box(BoxLayout.LINE_AXIS);
    gridBox.add(b6, constraints);

    b6.add(makeToolBtn(MicropolisTool.AIRPORT));

    // add glue to make all elements align toward top
    constraints.gridy++;
    constraints.weighty = 1.0;
    gridBox.add(new JLabel(), constraints);

    return toolBar;
  }

  private void selectTool(MicropolisTool newTool) {
    toolButtons.get(newTool).setSelected(true);
    if (newTool == currentTool) {
      return;
    }

    if (currentTool != null) {
      toolButtons.get(currentTool).setSelected(false);
    }

    currentTool = newTool;

    currentToolLbl.setText(
        STRINGS.containsKey("tool." + currentTool.name() + ".name")
            ? STRINGS.getString("tool." + currentTool.name() + ".name")
            : currentTool.name());

    int cost = currentTool.getCost();
    currentToolCostLbl.setText(cost != 0 ? formatFunds(cost) : " ");
  }

  public void doNewCity(boolean firstTime) {
    boolean timerEnabled = isTimerActive();
    if (timerEnabled) {
      stopTimer();
    }

    new NewCityDialog(this, !firstTime).setVisible(true);

    if (timerEnabled) {
      startTimer();
    }
  }

  private void doZoom(int dir, Point mousePt) {
    int oldZoom = drawingArea.getTileWidth();
    int newZoom = dir < 0 ? oldZoom / 2 : oldZoom * 2;
    if (newZoom < 8) {
      newZoom = 8;
    }
    if (newZoom > 32) {
      newZoom = 32;
    }

    if (oldZoom != newZoom) {
      // preserve effective mouse position in viewport when changing zoom level
      double zoomFactor = (double) newZoom / oldZoom;
      Point pos = drawingAreaScroll.getViewport().getViewPosition();
      int newX = (int) Math.round(mousePt.x * zoomFactor - (mousePt.x - pos.x));
      int newY = (int) Math.round(mousePt.y * zoomFactor - (mousePt.y - pos.y));
      drawingArea.selectTileSize(newZoom);
      drawingAreaScroll.validate();
      drawingAreaScroll.getViewport().setViewPosition(new Point(newX, newY));
    }
  }

  public void doZoom(int dir) {
    Rectangle rect = drawingAreaScroll.getViewport().getViewRect();
    doZoom(dir, new Point(rect.x + rect.width / 2, rect.y + rect.height / 2));
  }

  private void updateDateLabel() {
    dateLbl.setText(formatGameDate(engine.getCityTime()));

    NumberFormat nf = NumberFormat.getInstance();
    popLbl.setText(nf.format(engine.getCityPopulation()));
  }

  public void startTimer() {
    Micropolis engine = this.engine;
    int count = engine.getSimSpeed().simStepsPerUpdate;

    assert !isTimerActive();

    if (engine.getSimSpeed() == Speed.PAUSED) return;

    if (currentEarthquake != null) {
      int interval = 3000 / MicropolisDrawingArea.SHAKE_STEPS;
      shakeTimer =
          new Timer(
              interval,
              _ -> {
                currentEarthquake.oneStep();
                if (currentEarthquake.count == 0) {
                  stopTimer();
                  currentEarthquake = null;
                  startTimer();
                }
              });
      shakeTimer.start();
      return;
    }

    ActionListener taskPerformer =
        _ -> {
          for (int i = 0; i < count; i++) {
            Animator.animate(engine);

            if (!engine.isAutoBudget() && engine.isBudgetTime()) {
              showAutoBudget();
              return;
            }
          }

          updateDateLabel();
          dirty2 = true;
        };
    taskPerformer = wrapActionListener(taskPerformer);

    simTimer = new Timer(engine.getSimSpeed().animationDelay, taskPerformer);
    simTimer.start();
  }

  public ActionListener wrapActionListener(final ActionListener actionListener) {
    return evt -> {
      try {
        actionListener.actionPerformed(evt);
      } catch (Throwable e) {
        showErrorMessage(e);
      }
    };
  }

  private void showErrorMessage(Throwable e) {
    StringWriter w = new StringWriter();
    e.printStackTrace(new PrintWriter(w));

    JTextPane stackTracePane = new JTextPane();
    stackTracePane.setEditable(false);
    stackTracePane.setText(w.toString());

    JScrollPane detailsPane = new JScrollPane(stackTracePane);
    detailsPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
    detailsPane.setPreferredSize(new Dimension(480, 240));
    detailsPane.setMinimumSize(new Dimension(0, 0));

    int rv =
        JOptionPane.showOptionDialog(
            this,
            e,
            STRINGS.getString("main.error_unexpected"),
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.ERROR_MESSAGE,
            null,
            new String[] {
              STRINGS.getString("main.error_show_stacktrace"),
              STRINGS.getString("main.error_close"),
              STRINGS.getString("main.error_shutdown")
            },
            1);
    if (rv == 0) {
      JOptionPane.showMessageDialog(
          this, detailsPane, STRINGS.getString("main.error_unexpected"), JOptionPane.ERROR_MESSAGE);
    }
    if (rv == 2) {
      rv =
          JOptionPane.showConfirmDialog(
              this,
              STRINGS.getString("error.shutdown_query"),
              STRINGS.getString("main.error_unexpected"),
              JOptionPane.OK_CANCEL_OPTION,
              JOptionPane.WARNING_MESSAGE);
      if (rv == JOptionPane.OK_OPTION) {
        System.exit(1);
      }
    }
  }

  @Override
  public void earthquakeStarted() {
    if (isTimerActive()) {
      stopTimer();
    }

    currentEarthquake = new EarthquakeStepper();
    currentEarthquake.oneStep();
    startTimer();
  }

  private void stopEarthquake() {
    drawingArea.shake(0);
    currentEarthquake = null;
  }

  public void stopTimer() {
    assert isTimerActive();

    if (simTimer != null) {
      simTimer.stop();
      simTimer = null;
    }
    if (shakeTimer != null) {
      shakeTimer.stop();
      shakeTimer = null;
    }
  }

  public boolean isTimerActive() {
    return simTimer != null || shakeTimer != null;
  }

  private void reloadFunds() {
    fundsLbl.setText(formatFunds(engine.getBudget().getTotalFunds()));
  }

  @Override
  public void cityMessage(MicropolisMessage message, CityLocation loc) {
    messagesPane.appendCityMessage(message);

    if (message.isUseNotificationPane() && loc != null) {
      notificationPane.showMessage(engine, message, loc.getX(), loc.getY());
    }
  }

  @Override
  public void fundsChanged() {
    reloadFunds();
  }

  @Override
  public void optionsChanged() {
    reloadOptions();
  }

  public void reloadOptions() {
    autoBudgetMenuItem.setSelected(engine.isAutoBudget());
    autoBulldozeMenuItem.setSelected(engine.isAutoBulldoze());
    disastersMenuItem.setSelected(engine.hasDisaster());
    soundsMenuItem.setSelected(doSounds);
    for (Map.Entry<Speed, JMenuItem> entry : priorityMenuItems.entrySet()) {
      entry.getValue().setSelected(engine.getSimSpeed() == entry.getKey());
    }
    for (int i = GameLevel.MIN_LEVEL; i <= GameLevel.MAX_LEVEL; i++) {
      difficultyMenuItems.get(i).setSelected(engine.getGameLevel() == i);
    }
  }

  @Override
  public void citySound(Sound sound, CityLocation loc) {
    if (!doSounds) return;

    URL audioFile = sound.getAudioFile();
    if (audioFile == null) return;

    boolean offScreen =
        !drawingAreaScroll
            .getViewport()
            .getViewRect()
            .contains(drawingArea.getTileBounds(loc.getX(), loc.getY()));
    if (sound == Sound.HONKHONK_LOW && offScreen) return;

    try {
      Clip clip = AudioSystem.getClip();
      clip.open(AudioSystem.getAudioInputStream(audioFile));
      clip.start();
      clip.addLineListener(
          event -> {
            if (event.getType().equals(LineEvent.Type.STOP)) {
              event.getLine().close();
            }
          });
    } catch (Exception e) {
      e.printStackTrace(System.err);
    }
  }

  private void showAutoBudget() {
    if (toolStroke == null) {
      showBudgetWindow();
    } else {
      autoBudgetPending = true;
    }
  }

  public void showBudgetWindow() {
    boolean timerEnabled = isTimerActive();
    if (timerEnabled) {
      stopTimer();
    }

    BudgetDialog dlg = new BudgetDialog(this, engine);
    dlg.setModal(true);
    dlg.setVisible(true);

    if (timerEnabled) {
      startTimer();
    }
  }

  private JMenuItem makeMapStateMenuItem(String stringPrefix, MapState state) {
    String caption = STRINGS.getString(stringPrefix);
    JMenuItem menuItem = new JRadioButtonMenuItem(caption);
    setupMenuItemKeys(menuItem, stringPrefix);
    menuItem.addActionListener(_ -> setMapState(state));
    mapStateMenuItems.put(state, menuItem);
    return menuItem;
  }

  private void setMapState(MapState state) {
    mapStateMenuItems.get(mapView.getMapState()).setSelected(false);
    mapStateMenuItems.get(state).setSelected(true);
    mapView.setMapState(state);
    setMapLegend(state);
  }

  private void setMapLegend(MapState state) {
    String key = "legend_image." + state.name();
    java.net.URL iconUrl = null;
    if (STRINGS.containsKey(key)) {
      String iconName = STRINGS.getString(key);
      iconUrl = MainWindow.class.getResource(iconName);
    }
    if (iconUrl != null) {
      mapLegendLbl.setIcon(new ImageIcon(iconUrl));
    } else {
      mapLegendLbl.setIcon(null);
    }
  }

  public File getCurrentFile() {
    return currentFile;
  }

  public void setCurrentFile(File currentFile) {
    this.currentFile = currentFile;
  }

  private class EarthquakeStepper {
    private int count;

    private void oneStep() {
      count = (count + 1) % MicropolisDrawingArea.SHAKE_STEPS;
      drawingArea.shake(count);
    }
  }

  private class ZoomInAction extends AbstractAction {
    @Override
    public void actionPerformed(ActionEvent e) {
      doZoom(1);
    }
  }

  private class ZoomOutAction extends AbstractAction {
    @Override
    public void actionPerformed(ActionEvent e) {
      doZoom(-1);
    }
  }

  private class EscapeAction extends AbstractAction {
    @Override
    public void actionPerformed(ActionEvent e) {
      onEscapePressed();
    }

    private void onEscapePressed() {
      // if currently dragging a tool...
      if (toolStroke != null) {
        // cancel the current mouse operation
        toolStroke = null;
        drawingArea.setToolPreview(null);
        drawingArea.setToolCursor(null);
      } else {
        // dismiss any alerts currently visible
        notificationPane.setVisible(false);
      }
    }
  }

  private class DrawingAreaMouseAdapter extends MouseAdapter {
    @Override
    public void mousePressed(MouseEvent ev) {
      try {
        onToolDown(ev);
      } catch (Throwable e) {
        showErrorMessage(e);
      }
    }

    private void doQueryTool(int xpos, int ypos) {
      if (!engine.testBounds(xpos, ypos)) return;

      ZoneStatus z = engine.queryZoneStatus(xpos, ypos);
      notificationPane.showZoneStatus(engine, xpos, ypos, z);
    }

    private void previewTool() {
      assert toolStroke != null;
      assert currentTool != null;

      drawingArea.setToolCursor(toolStroke.getBounds(), currentTool);
      drawingArea.setToolPreview(toolStroke.getPreview());
    }

    private void onToolDown(MouseEvent ev) {
      if (ev.getButton() == MouseEvent.BUTTON3) {
        CityLocation loc = drawingArea.getCityLocation(ev.getX(), ev.getY());
        doQueryTool(loc.getX(), loc.getY());
        return;
      }

      if (ev.getButton() != MouseEvent.BUTTON1) return;

      if (currentTool == null) return;

      CityLocation loc = drawingArea.getCityLocation(ev.getX(), ev.getY());
      int x = loc.getX();
      int y = loc.getY();

      if (currentTool == MicropolisTool.QUERY) {
        doQueryTool(x, y);
        toolStroke = null;
      } else {
        toolStroke = currentTool.beginStroke(engine, x, y);
        previewTool();
      }

      lastX = x;
      lastY = y;
    }

    private void onToolDrag(MouseEvent ev) {
      if (currentTool == null) return;
      if ((ev.getModifiersEx() & InputEvent.BUTTON1_DOWN_MASK) == 0) return;

      CityLocation loc = drawingArea.getCityLocation(ev.getX(), ev.getY());
      int x = loc.getX();
      int y = loc.getY();
      if (x == lastX && y == lastY) return;

      if (toolStroke != null) {
        toolStroke.dragTo(x, y);
        previewTool();
      } else if (currentTool == MicropolisTool.QUERY) {
        doQueryTool(x, y);
      }

      lastX = x;
      lastY = y;
    }

    private void onToolHover(MouseEvent ev) {
      if (currentTool == null || currentTool == MicropolisTool.QUERY) {
        drawingArea.setToolCursor(null);
        return;
      }

      CityLocation loc = drawingArea.getCityLocation(ev.getX(), ev.getY());
      int x = loc.getX();
      int y = loc.getY();
      int w = currentTool.getSize();
      int h = currentTool.getSize();

      if (w >= 3) x--;
      if (h >= 3) y--;

      drawingArea.setToolCursor(new CityRect(x, y, w, h), currentTool);
    }

    private void onToolExited() {
      drawingArea.setToolCursor(null);
    }

    private void showToolResult(CityLocation loc, ToolResult result) {
      switch (result) {
        case SUCCESS:
          citySound(currentTool == MicropolisTool.BULLDOZER ? Sound.BULLDOZE : Sound.BUILD, loc);
          dirty1 = true;
          break;

        case NONE:
          break;
        case UH_OH:
          messagesPane.appendCityMessage(MicropolisMessage.BULLDOZE_FIRST);
          citySound(Sound.UHUH, loc);
          break;

        case INSUFFICIENT_FUNDS:
          messagesPane.appendCityMessage(MicropolisMessage.INSUFFICIENT_FUNDS);
          citySound(Sound.SORRY, loc);
          break;

        default:
          assert false;
      }
    }

    @Override
    public void mouseReleased(MouseEvent ev) {
      try {
        onToolUp(ev);
      } catch (Throwable e) {
        showErrorMessage(e);
      }
    }

    private void onToolUp(MouseEvent ev) {
      if (toolStroke != null) {
        drawingArea.setToolPreview(null);

        CityLocation loc = toolStroke.getLocation();
        ToolResult tr = toolStroke.apply();
        showToolResult(loc, tr);
        toolStroke = null;
      }

      onToolHover(ev);

      if (autoBudgetPending) {
        autoBudgetPending = false;
        showBudgetWindow();
      }
    }

    @Override
    public void mouseDragged(MouseEvent ev) {
      try {
        onToolDrag(ev);
      } catch (Throwable e) {
        showErrorMessage(e);
      }
    }

    @Override
    public void mouseMoved(MouseEvent ev) {
      try {
        onToolHover(ev);
      } catch (Throwable e) {
        showErrorMessage(e);
      }
    }

    @Override
    public void mouseExited(MouseEvent ev) {
      try {
        onToolExited();
      } catch (Throwable e) {
        showErrorMessage(e);
      }
    }

    @Override
    public void mouseWheelMoved(MouseWheelEvent evt) {
      try {
        onMouseWheelMoved(evt);
      } catch (Throwable e) {
        showErrorMessage(e);
      }
    }

    private void onMouseWheelMoved(MouseWheelEvent evt) {
      if (evt.getWheelRotation() < 0) {
        doZoom(1, evt.getPoint());
      } else {
        doZoom(-1, evt.getPoint());
      }
    }
  }

  private class MainWindowAdapter extends WindowAdapter {
    @Override
    public void windowClosing(WindowEvent e) {
      closeWindow();
    }

    @Override
    public void windowClosed(WindowEvent e) {
      onWindowClosed();
    }

    private void onWindowClosed() {
      if (isTimerActive()) {
        stopTimer();
      }
    }
  }
}
