package micropolisj.utilities;

import static micropolisj.gui.MainWindow.STRINGS;

import java.io.File;
import java.io.IOException;
import java.text.MessageFormat;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.prefs.Preferences;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import micropolisj.engine.*;
import micropolisj.gui.MainWindow;

/** Utility for generating the menu or the MainWindow of the game. */
public class MenuGenerator {
  /**
   * Generates the menu bar and adds it to the passed MainWindow.
   *
   * @param window the MainWindow to which the menu bar is attached.
   */
  public static void makeMenu(final MainWindow window) {
    JMenuBar menuBar = new JMenuBar();
    addGameMenu(window, menuBar);
    addOptionsMenu(window, menuBar);
    addDisastersMenu(window, menuBar);
    addPriorityMenu(window, menuBar);
    addWindowsMenu(window, menuBar);
    addHelpMenu(window, menuBar);
    window.setJMenuBar(menuBar);
  }

  private static void addGameMenu(MainWindow window, JMenuBar menuBar) {
    JMenu gameMenu = getGameMenu(menuBar);
    addNewMenuItem(window, gameMenu);
    addLoadMenuItem(window, gameMenu);
    addSaveMenuItem(window, gameMenu);
    addSaveAsMenuItem(window, gameMenu);
    addExitMenuItem(window, gameMenu);
  }

  private static JMenu getGameMenu(JMenuBar menuBar) {
    JMenu gameMenu = new JMenu(STRINGS.getString("menu.game"));
    MainWindow.setupMenuKeys(gameMenu, "menu.game");
    menuBar.add(gameMenu);
    return gameMenu;
  }

  private static void addNewMenuItem(MainWindow window, JMenu gameMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.game.new"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.game.new");
    menuItem.addActionListener(window.wrapActionListener(_ -> onNewCityClicked(window)));
    gameMenu.add(menuItem);
  }

  private static void addLoadMenuItem(MainWindow window, JMenu gameMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.game.load"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.game.load");
    menuItem.addActionListener(window.wrapActionListener(_ -> onLoadGameClicked(window)));
    gameMenu.add(menuItem);
  }

  private static void addSaveMenuItem(MainWindow window, JMenu gameMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.game.save"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.game.save");
    menuItem.addActionListener(window.wrapActionListener(_ -> onSaveCityClicked(window)));
    gameMenu.add(menuItem);
  }

  private static void addSaveAsMenuItem(MainWindow window, JMenu gameMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.game.save_as"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.game.save_as");
    menuItem.addActionListener(window.wrapActionListener(_ -> onSaveCityAsClicked(window)));
    gameMenu.add(menuItem);
  }

  private static void addExitMenuItem(MainWindow window, JMenu gameMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.game.exit"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.game.exit");
    menuItem.addActionListener(window.wrapActionListener(_ -> window.closeWindow()));
    gameMenu.add(menuItem);
  }

  private static void addOptionsMenu(MainWindow window, JMenuBar menuBar) {
    JMenu optionsMenu = getOptionsMenu(menuBar);
    addLevelMenu(window, optionsMenu);
    addAutoBudgetMenuItem(window, optionsMenu);
    addAutoBulldozeMenuItem(window, optionsMenu);
    addDisastersMenuItem(window, optionsMenu);
    addSoundMenuItem(window, optionsMenu);
    addZoomInMenuItem(window, optionsMenu);
    addZoomOutMenuItem(window, optionsMenu);
  }

  private static JMenu getOptionsMenu(JMenuBar menuBar) {
    JMenu optionsMenu = new JMenu(STRINGS.getString("menu.options"));
    MainWindow.setupMenuKeys(optionsMenu, "menu.options");
    menuBar.add(optionsMenu);
    return optionsMenu;
  }

  private static void addLevelMenu(MainWindow window, JMenu optionsMenu) {
    JMenu levelMenu = getLevelMenu(optionsMenu);
    addDifficultyMenuItems(window, levelMenu);
  }

  private static JMenu getLevelMenu(JMenu optionsMenu) {
    JMenu levelMenu = new JMenu(STRINGS.getString("menu.difficulty"));
    MainWindow.setupMenuKeys(levelMenu, "menu.difficulty");
    optionsMenu.add(levelMenu);
    return levelMenu;
  }

  private static void addDifficultyMenuItems(MainWindow window, JMenu levelMenu) {
    JMenuItem menuItem;
    final Map<Integer, JMenuItem> difficultyMenuItems = new HashMap<>();

    for (int i = GameLevel.MIN_LEVEL; i <= GameLevel.MAX_LEVEL; i++) {
      int level = i;
      menuItem = new JRadioButtonMenuItem(STRINGS.getString("menu.difficulty." + level));
      MainWindow.setupMenuItemKeys(menuItem, "menu.difficulty." + level);
      menuItem.addActionListener(
          window.wrapActionListener(_ -> onDifficultyClicked(window, level)));
      levelMenu.add(menuItem);
      difficultyMenuItems.put(level, menuItem);
    }

    window.setDifficultyMenuItems(difficultyMenuItems);
  }

  private static void addAutoBudgetMenuItem(MainWindow window, JMenu optionsMenu) {
    final JMenuItem autoBudgetMenuItem =
        new JCheckBoxMenuItem(STRINGS.getString("menu.options.auto_budget"));
    MainWindow.setupMenuItemKeys(autoBudgetMenuItem, "menu.options.auto_budget");
    autoBudgetMenuItem.addActionListener(
        window.wrapActionListener(_ -> onAutoBudgetClicked(window)));
    optionsMenu.add(autoBudgetMenuItem);
    window.setAutoBudgetMenuItem(autoBudgetMenuItem);
  }

  private static void addAutoBulldozeMenuItem(MainWindow window, JMenu optionsMenu) {
    final JMenuItem autoBulldozeMenuItem =
        new JCheckBoxMenuItem(STRINGS.getString("menu.options.auto_bulldoze"));
    MainWindow.setupMenuItemKeys(autoBulldozeMenuItem, "menu.options.auto_bulldoze");
    autoBulldozeMenuItem.addActionListener(
        window.wrapActionListener(_ -> onAutoBulldozeClicked(window)));
    optionsMenu.add(autoBulldozeMenuItem);
    window.setAutoBulldozeMenuItem(autoBulldozeMenuItem);
  }

  private static void addDisastersMenuItem(MainWindow window, JMenu optionsMenu) {
    final JMenuItem disastersMenuItem =
        new JCheckBoxMenuItem(STRINGS.getString("menu.options.disasters"));
    MainWindow.setupMenuItemKeys(disastersMenuItem, "menu.options.disasters");
    disastersMenuItem.addActionListener(window.wrapActionListener(_ -> onDisastersClicked(window)));
    optionsMenu.add(disastersMenuItem);
    window.setDisastersMenuItem(disastersMenuItem);
  }

  private static void addSoundMenuItem(MainWindow window, JMenu optionsMenu) {
    final JMenuItem soundsMenuItem = new JCheckBoxMenuItem(STRINGS.getString("menu.options.sound"));
    MainWindow.setupMenuItemKeys(soundsMenuItem, "menu.options.sound");
    soundsMenuItem.addActionListener(window.wrapActionListener(_ -> onSoundClicked(window)));
    optionsMenu.add(soundsMenuItem);
    window.setSoundsMenuItem(soundsMenuItem);
  }

  private static void addZoomInMenuItem(MainWindow window, JMenu optionsMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.options.zoom_in"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.options.zoom_in");
    menuItem.addActionListener(window.wrapActionListener(_ -> window.doZoom(1)));
    optionsMenu.add(menuItem);
  }

  private static void addZoomOutMenuItem(MainWindow window, JMenu optionsMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.options.zoom_out"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.options.zoom_out");
    menuItem.addActionListener(window.wrapActionListener(_ -> window.doZoom(-1)));
    optionsMenu.add(menuItem);
  }

  private static void addDisastersMenu(MainWindow window, JMenuBar menuBar) {
    JMenu disastersMenu = getDisastersMenu(menuBar);
    addMonsterMenuItem(window, disastersMenu);
    addFireMenuItem(window, disastersMenu);
    addFloodMenuItem(window, disastersMenu);
    addMeltdownMenuItem(window, disastersMenu);
    addTornadoMenuItem(window, disastersMenu);
    addEarthquakeMenuItem(window, disastersMenu);
  }

  private static void addPriorityMenu(MainWindow window, JMenuBar menuBar) {
    JMenu priorityMenu = getPriorityMenu(menuBar);
    addSpeedMenuItems(window, priorityMenu);
  }

  private static void addWindowsMenu(MainWindow window, JMenuBar menuBar) {
    JMenu windowsMenu = getWindowsMenu(menuBar);
    addBudgetMenuItem(window, windowsMenu);
    addEvaluationMenuItem(window, windowsMenu);
    addGraphMenuItem(window, windowsMenu);
  }

  private static void addHelpMenu(MainWindow window, JMenuBar menuBar) {
    JMenu helpMenu = getHelpMenu(menuBar);
    addAboutMenu(window, helpMenu);
  }

  private static JMenu getDisastersMenu(JMenuBar menuBar) {
    JMenu disastersMenu = new JMenu(STRINGS.getString("menu.disasters"));
    MainWindow.setupMenuKeys(disastersMenu, "menu.disasters");
    menuBar.add(disastersMenu);
    return disastersMenu;
  }

  private static void addMonsterMenuItem(MainWindow window, JMenu disastersMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.disasters.MONSTER"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.disasters.MONSTER");
    menuItem.addActionListener(
        window.wrapActionListener(_ -> onInvokeDisasterClicked(window, Disaster.MONSTER)));
    disastersMenu.add(menuItem);
  }

  private static void addFireMenuItem(MainWindow window, JMenu disastersMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.disasters.FIRE"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.disasters.FIRE");
    menuItem.addActionListener(
        window.wrapActionListener(_ -> onInvokeDisasterClicked(window, Disaster.FIRE)));
    disastersMenu.add(menuItem);
  }

  private static void addFloodMenuItem(MainWindow window, JMenu disastersMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.disasters.FLOOD"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.disasters.FLOOD");
    menuItem.addActionListener(
        window.wrapActionListener(_ -> onInvokeDisasterClicked(window, Disaster.FLOOD)));
    disastersMenu.add(menuItem);
  }

  private static void addMeltdownMenuItem(MainWindow window, JMenu disastersMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.disasters.MELTDOWN"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.disasters.MELTDOWN");
    menuItem.addActionListener(
        window.wrapActionListener(_ -> onInvokeDisasterClicked(window, Disaster.MELTDOWN)));
    disastersMenu.add(menuItem);
  }

  private static void addTornadoMenuItem(MainWindow window, JMenu disastersMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.disasters.TORNADO"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.disasters.TORNADO");
    menuItem.addActionListener(
        window.wrapActionListener(_ -> onInvokeDisasterClicked(window, Disaster.TORNADO)));
    disastersMenu.add(menuItem);
  }

  private static void addEarthquakeMenuItem(MainWindow window, JMenu disastersMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.disasters.EARTHQUAKE"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.disasters.EARTHQUAKE");
    menuItem.addActionListener(
        window.wrapActionListener(_ -> onInvokeDisasterClicked(window, Disaster.EARTHQUAKE)));
    disastersMenu.add(menuItem);
  }

  private static JMenu getPriorityMenu(JMenuBar menuBar) {
    JMenu priorityMenu = new JMenu(STRINGS.getString("menu.speed"));
    MainWindow.setupMenuKeys(priorityMenu, "menu.speed");
    menuBar.add(priorityMenu);
    return priorityMenu;
  }

  private static void addSpeedMenuItems(MainWindow window, JMenu priorityMenu) {
    final Map<Speed, JMenuItem> priorityMenuItems = new EnumMap<>(Speed.class);
    addSuperFastMenuItem(window, priorityMenu, priorityMenuItems);
    addFastMenuItem(window, priorityMenu, priorityMenuItems);
    addNormalSpeedMenuItem(window, priorityMenu, priorityMenuItems);
    addSlowMenuItem(window, priorityMenu, priorityMenuItems);
    addPausedMenuItem(window, priorityMenu, priorityMenuItems);
    window.setPriorityMenuItems(priorityMenuItems);
  }

  private static void addSuperFastMenuItem(
      MainWindow window, JMenu priorityMenu, Map<Speed, JMenuItem> priorityMenuItems) {
    JMenuItem menuItem;
    menuItem = new JRadioButtonMenuItem(STRINGS.getString("menu.speed.SUPER_FAST"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.speed.SUPER_FAST");
    menuItem.addActionListener(
        window.wrapActionListener(_ -> onPriorityClicked(window, Speed.SUPER_FAST)));
    priorityMenu.add(menuItem);
    priorityMenuItems.put(Speed.SUPER_FAST, menuItem);
  }

  private static void addFastMenuItem(
      MainWindow window, JMenu priorityMenu, Map<Speed, JMenuItem> priorityMenuItems) {
    JMenuItem menuItem;
    menuItem = new JRadioButtonMenuItem(STRINGS.getString("menu.speed.FAST"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.speed.FAST");
    menuItem.addActionListener(
        window.wrapActionListener(_ -> onPriorityClicked(window, Speed.FAST)));
    priorityMenu.add(menuItem);
    priorityMenuItems.put(Speed.FAST, menuItem);
  }

  private static void addNormalSpeedMenuItem(
      MainWindow window, JMenu priorityMenu, Map<Speed, JMenuItem> priorityMenuItems) {
    JMenuItem menuItem;
    menuItem = new JRadioButtonMenuItem(STRINGS.getString("menu.speed.NORMAL"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.speed.NORMAL");
    menuItem.addActionListener(
        window.wrapActionListener(_ -> onPriorityClicked(window, Speed.NORMAL)));
    priorityMenu.add(menuItem);
    priorityMenuItems.put(Speed.NORMAL, menuItem);
  }

  private static void addSlowMenuItem(
      MainWindow window, JMenu priorityMenu, Map<Speed, JMenuItem> priorityMenuItems) {
    JMenuItem menuItem;
    menuItem = new JRadioButtonMenuItem(STRINGS.getString("menu.speed.SLOW"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.speed.SLOW");
    menuItem.addActionListener(
        window.wrapActionListener(_ -> onPriorityClicked(window, Speed.SLOW)));
    priorityMenu.add(menuItem);
    priorityMenuItems.put(Speed.SLOW, menuItem);
  }

  private static void addPausedMenuItem(
      MainWindow window, JMenu priorityMenu, Map<Speed, JMenuItem> priorityMenuItems) {
    JMenuItem menuItem;
    menuItem = new JRadioButtonMenuItem(STRINGS.getString("menu.speed.PAUSED"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.speed.PAUSED");
    menuItem.addActionListener(
        window.wrapActionListener(_ -> onPriorityClicked(window, Speed.PAUSED)));
    priorityMenu.add(menuItem);
    priorityMenuItems.put(Speed.PAUSED, menuItem);
  }

  private static JMenu getWindowsMenu(JMenuBar menuBar) {
    JMenu windowsMenu = new JMenu(STRINGS.getString("menu.windows"));
    MainWindow.setupMenuKeys(windowsMenu, "menu.windows");
    menuBar.add(windowsMenu);
    return windowsMenu;
  }

  private static void addBudgetMenuItem(MainWindow window, JMenu windowsMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.windows.budget"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.windows.budget");
    menuItem.addActionListener(window.wrapActionListener(_ -> onViewBudgetClicked(window)));
    windowsMenu.add(menuItem);
  }

  private static void addEvaluationMenuItem(MainWindow window, JMenu windowsMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.windows.evaluation"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.windows.evaluation");
    menuItem.addActionListener(window.wrapActionListener(_ -> onViewEvaluationClicked(window)));
    windowsMenu.add(menuItem);
  }

  private static void addGraphMenuItem(MainWindow window, JMenu windowsMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.windows.graph"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.windows.graph");
    menuItem.addActionListener(window.wrapActionListener(_ -> onViewGraphClicked(window)));
    windowsMenu.add(menuItem);
  }

  private static JMenu getHelpMenu(JMenuBar menuBar) {
    JMenu helpMenu = new JMenu(STRINGS.getString("menu.help"));
    MainWindow.setupMenuKeys(helpMenu, "menu.help");
    menuBar.add(helpMenu);
    return helpMenu;
  }

  private static void addAboutMenu(MainWindow window, JMenu helpMenu) {
    JMenuItem menuItem;
    menuItem = new JMenuItem(STRINGS.getString("menu.help.about"));
    MainWindow.setupMenuItemKeys(menuItem, "menu.help.about");
    menuItem.addActionListener(window.wrapActionListener(_ -> onAboutClicked(window)));
    helpMenu.add(menuItem);
  }

  private static void onNewCityClicked(final MainWindow window) {
    if (window.maybeSaveCity()) {
      window.doNewCity(false);
    }
  }

  private static void onLoadGameClicked(final MainWindow window) {
    // check if user wants to save their current city
    if (!window.maybeSaveCity()) {
      return;
    }

    boolean timerEnabled = window.isTimerActive();

    if (timerEnabled) {
      window.stopTimer();
    }

    try {
      JFileChooser fc = new JFileChooser();
      FileNameExtensionFilter filter1 =
          new FileNameExtensionFilter(STRINGS.getString("cty_file"), MainWindow.EXTENSION);
      fc.setFileFilter(filter1);
      assert !window.isTimerActive();
      int rv = fc.showOpenDialog(window);

      if (rv == JFileChooser.APPROVE_OPTION) {
        File file = fc.getSelectedFile();
        Micropolis newEngine = CityLoader.loadCityFromFile(file);
        window.setEngine(newEngine);
        window.setCurrentFile(file);
        window.makeClean();
      }
    } catch (Exception e) {
      e.printStackTrace(System.err);
      JOptionPane.showMessageDialog(
          window, e, STRINGS.getString("main.error_caption"), JOptionPane.ERROR_MESSAGE);
    } finally {
      if (timerEnabled) {
        window.startTimer();
      }
    }
  }

  private static void onSaveCityClicked(final MainWindow window) {
    final File currentFile = window.getCurrentFile();

    if (currentFile == null) {
      onSaveCityAsClicked(window);
      return;
    }

    try {
      CitySaver.save(window.getEngine(), currentFile);
      window.makeClean();
    } catch (IOException e) {
      e.printStackTrace(System.err);
      JOptionPane.showMessageDialog(
          window, e, STRINGS.getString("main.error_caption"), JOptionPane.ERROR_MESSAGE);
    }
  }

  private static void onSaveCityAsClicked(final MainWindow window) {
    boolean timerEnabled = window.isTimerActive();

    if (timerEnabled) {
      window.stopTimer();
    }

    try {
      JFileChooser fc = new JFileChooser();
      FileNameExtensionFilter filter1 =
          new FileNameExtensionFilter(STRINGS.getString("cty_file"), MainWindow.EXTENSION);
      fc.setFileFilter(filter1);
      int rv = fc.showSaveDialog(window);

      if (rv == JFileChooser.APPROVE_OPTION) {
        File currentFile = fc.getSelectedFile();

        if (!currentFile.getName().endsWith("." + MainWindow.EXTENSION)) {
          currentFile = new File(currentFile.getPath() + "." + MainWindow.EXTENSION);
        }

        window.setCurrentFile(currentFile);
        CitySaver.save(window.getEngine(), currentFile);
        window.makeClean();
      }
    } catch (Exception e) {
      e.printStackTrace(System.err);
      JOptionPane.showMessageDialog(
          window, e, STRINGS.getString("main.error_caption"), JOptionPane.ERROR_MESSAGE);
    } finally {
      if (timerEnabled) {
        window.startTimer();
      }
    }
  }

  private static void onDifficultyClicked(final MainWindow window, final int newDifficulty) {
    window.getEngine().setGameLevel(newDifficulty);
  }

  private static void onAutoBudgetClicked(final MainWindow window) {
    window.setDirty1(true);
    window.getEngine().toggleAutoBudget();
  }

  private static void onAutoBulldozeClicked(final MainWindow window) {
    window.setDirty1(true);
    window.getEngine().toggleAutoBulldoze();
  }

  private static void onDisastersClicked(final MainWindow window) {
    window.setDirty1(true);
    window.getEngine().toggleDisasters();
  }

  private static void onSoundClicked(final MainWindow window) {
    boolean doSounds = !window.isDoSounds();
    window.setDoSounds(doSounds);
    Preferences prefs = Preferences.userNodeForPackage(MainWindow.class);
    prefs.putBoolean(MainWindow.SOUNDS_PREF, doSounds);
    window.reloadOptions();
  }

  private static void onInvokeDisasterClicked(final MainWindow window, final Disaster disaster) {
    window.setDirty1(true);
    final Micropolis engine = window.getEngine();

    switch (disaster) {
      case FIRE:
        DisasterGenerator.makeFire(engine);
        break;
      case FLOOD:
        DisasterGenerator.makeFlood(engine);
        break;
      case MONSTER:
        DisasterGenerator.makeMonster(engine);
        break;
      case MELTDOWN:
        if (!DisasterGenerator.makeMeltdown(engine)) {
          window.getMessagesPane().appendCityMessage(MicropolisMessage.NO_NUCLEAR_PLANTS);
        }

        break;
      case TORNADO:
        DisasterGenerator.makeTornado(engine);
        break;
      case EARTHQUAKE:
        DisasterGenerator.makeEarthquake(engine);
        break;
      default:
        assert false; // unknown disaster
    }
  }

  private static void onPriorityClicked(final MainWindow window, final Speed newSpeed) {
    if (window.isTimerActive()) {
      window.stopTimer();
    }

    window.getEngine().setSpeed(newSpeed);
    window.startTimer();
  }

  private static void onViewBudgetClicked(final MainWindow window) {
    window.setDirty1(true);
    window.showBudgetWindow();
  }

  private static void onViewEvaluationClicked(final MainWindow window) {
    window.getEvaluationPane().setVisible(true);
  }

  private static void onViewGraphClicked(final MainWindow window) {
    window.getGraphsPane().setVisible(true);
  }

  private static void onAboutClicked(final MainWindow window) {
    String version = window.getClass().getPackage().getImplementationVersion();
    String versionStr = MessageFormat.format(STRINGS.getString("main.version_string"), version);
    versionStr = versionStr.replace("%java.version%", System.getProperty("java.version"));
    versionStr = versionStr.replace("%java.vendor%", System.getProperty("java.vendor"));
    JLabel appNameLbl = new JLabel(versionStr);
    JLabel appDetailsLbl = new JLabel(STRINGS.getString("main.about_text"));
    JComponent[] inputs = {appNameLbl, appDetailsLbl};
    JOptionPane.showMessageDialog(
        window,
        inputs,
        STRINGS.getString("main.about_caption"),
        JOptionPane.PLAIN_MESSAGE,
        MainWindow.APP_ICON);
  }
}
