package io.tvos.settings;

import static io.tvos.settings.SettingsScreen.*;

/** Settings input decisions. The view applies effects and keeps animation/lifecycle ownership. */
public final class SettingsActions {
    private SettingsActions() { }

    public enum Action {
        NONE, NAME, STORAGE, SELECT_OPTION, SLEEP_NOW, SELECT_SLEEP_TIMER, HOME_MODE, SELECT_HOME_VIEW, SELECT_HOME_SCREEN, SELECT_MOVIE_SERVICE, SELECT_CITY, SELECT_COUNTRY, SELECT_TV, SELECT_LANGUAGE, TV_PICKER, OPEN_REGION, SELECT_VPN, SELECT_KEY, CATEGORY, SHELF,
        KEY_PICKER, ADVANCED_KEYS, OPEN_ACCESSIBILITY, CITY_PICKER, HOME_ADJUST, AIRPLAY, REMOTES, SHELF_EDITOR, DOWNLOAD,
        MENU_ADJUST, CHECK_UPDATE, AUTO_UPDATE, MENU_BUTTON,
        REGION_TOGGLE, VPN_PICKER, DATE_TOGGLE, WEATHER_TOGGLE, PREVIEW, CATEGORY_EDITOR,
        BUTTON_EDITOR, HOME_CHOICE, TV_SETTINGS, RESET_CONFIRM, RESTART, OPTIMIZE_ACTION, OPTIMIZE_SCREEN(OPTIMIZE),
        MEDIA_SCREEN(MEDIA), MOVIE_SERVICE_SCREEN(MOVIE_SERVICE), GENERAL_SCREEN(GENERAL), SCREENSAVER_SCREEN(SCREENSAVER),
        ACCESSIBILITY_SCREEN(ACCESSIBILITY), DOWNLOADS_SCREEN(APPS_DOWNLOADS),
        TOP_PANEL_SCREEN(TOP_PANEL), WIDGETS_SCREEN(WIDGETS), SYSTEM_SCREEN(SYSTEM),
        HOME_SCREEN_MODE_SCREEN(HOME_SCREEN), HOME_VIEW_SCREEN(HOME_VIEW), HOME_CARD_STYLE_SCREEN(HOME_CARD_STYLE), ABOUT_SCREEN(ABOUT), DATE_SCREEN(DATE_TIME), WEATHER_SCREEN(WEATHER),
        THEME_SCREEN(THEME_CHOICE), TEMPERATURE_SCREEN(TEMPERATURE_CHOICE), WEATHER_CHOICE_SCREEN(WEATHER_CHOICE), DREAM_SCREEN(DREAM_CHOICE), SLIDESHOW_SCREEN(SLIDESHOW_STYLE), SLEEP_TIMER_SCREEN(SLEEP_TIMER), CITY_SCREEN(CITY), LANGUAGE_SCREEN(LANGUAGE), UPDATES_SCREEN(UPDATES), RESET_SCREEN(RESET);

        public final int targetScreen;
        Action() { targetScreen = -1; }
        Action(int screen) { targetScreen = screen; }
    }

    public enum Adjustment {
        NONE, HOME, WEATHER, DATE, DREAM_SOURCE, DREAM_CLOCK, DREAM_LOCATION, DREAM_WEATHER,
        AUTO_UPDATE, TRANSPARENCY, MOTION, REGION_MODE, MENU_BUTTON, GENERAL, TEMPERATURE, CLICKS
    }

    public static boolean canAdjust(int screen, int row, int buttonCount) {
        switch (screen) {
            case HOME_SETTINGS: case DATE_TIME: return true;
            case WEATHER: return false;
            case TOP_PANEL: return row == 2;
            case REMOTE_KEYS: return false;
            case MEDIA: return row == 1;
            case GENERAL: return row == 5;
            case SCREENSAVER: return row >= 2 && row < 5;
            case UPDATES: return row == 1;
            case ACCESSIBILITY: return row < 2;
            case CITY: return row == 0;
            case MENU_BUTTONS: return row < buttonCount;
            default: return false;
        }
    }

    public static Adjustment adjustment(int screen, int row) {
        switch (screen) {
            case HOME_SETTINGS: return Adjustment.HOME;
            case REMOTE_KEYS: return Adjustment.NONE;
            case WEATHER: return row == 2 ? Adjustment.TEMPERATURE : row == 0 ? Adjustment.WEATHER : Adjustment.NONE;
            case TOP_PANEL: return row == 2 ? Adjustment.DATE : Adjustment.NONE;
            case DATE_TIME: return Adjustment.DATE;
            case SCREENSAVER:
                switch (row) {
                    case 0: return Adjustment.DREAM_SOURCE;
                    case 2: return Adjustment.DREAM_CLOCK;
                    case 3: return Adjustment.DREAM_LOCATION;
                    case 4: return Adjustment.DREAM_WEATHER;
                    default: return Adjustment.NONE;
                }
            case UPDATES: return row == 1 ? Adjustment.AUTO_UPDATE : Adjustment.NONE;
            case ACCESSIBILITY: return row == 0 ? Adjustment.TRANSPARENCY : row == 1 ? Adjustment.MOTION : Adjustment.NONE;
            case CITY: return row == 0 ? Adjustment.REGION_MODE : Adjustment.NONE;
            case MENU_BUTTONS: return Adjustment.MENU_BUTTON;
            case MEDIA: return row == 1 ? Adjustment.CLICKS : Adjustment.NONE;
            case GENERAL: return Adjustment.GENERAL;
            default: return Adjustment.NONE;
        }
    }

    public static Action activation(int screen, int row, int pickFor, boolean citySetting,
                             int buttonCount, boolean vpnEnabled) {
        switch (screen) {
            case THEME_CHOICE: case TEMPERATURE_CHOICE: case WEATHER_CHOICE: case DREAM_CHOICE: case SLIDESHOW_STYLE: return Action.SELECT_OPTION;
            case ABOUT: return Action.NAME;
            case HOME_CHOICE: return Action.HOME_MODE;
            case PICKER: return pickFor == PICK_REGION ? Action.SELECT_COUNTRY : pickFor == PICK_TV ? Action.SELECT_TV : pickFor == PICK_CITY ? Action.SELECT_CITY : pickFor == PICK_VPN ? Action.SELECT_VPN : Action.SELECT_KEY;
            case CATEGORY_EDIT: return Action.CATEGORY;
            case SHELF_EDIT: return Action.SHELF;
            case REMOTE_KEYS: return row == REMOTE_ADVANCED_ROW ? Action.ADVANCED_KEYS
                    : row == REMOTE_ACCESSIBILITY_ROW ? Action.OPEN_ACCESSIBILITY : Action.KEY_PICKER;
            case HOME_SETTINGS: return citySetting ? Action.CITY_PICKER : Action.HOME_ADJUST;
            case MAIN:
                switch (row) {
                    case 0: return Action.GENERAL_SCREEN;
                    case 1: return Action.MEDIA_SCREEN;
                    case 2: return Action.SCREENSAVER_SCREEN;
                    case 3: return Action.AIRPLAY;
                    case 4: return Action.REMOTES;
                    case 5: return Action.ACCESSIBILITY_SCREEN;
                    case 6: return Action.DOWNLOADS_SCREEN;
                    case 7: return Action.SHELF_EDITOR;
                    case 8: return Action.TOP_PANEL_SCREEN;
                    case 9: return Action.SYSTEM_SCREEN;
                    case 10: return Action.SLEEP_NOW;
                    default: return Action.NONE;
                }
            case MEDIA: return row == 0 ? Action.MOVIE_SERVICE_SCREEN : row == 1 ? Action.MENU_ADJUST : row == 2 ? Action.TV_PICKER : Action.NONE;
            case LANGUAGE: return Action.SELECT_LANGUAGE;
            case HOME_SCREEN: return row == 0 ? Action.HOME_VIEW_SCREEN : row == 1 ? Action.HOME_CARD_STYLE_SCREEN : row == 2 ? Action.CATEGORY_EDITOR : Action.NONE;
            case HOME_VIEW: return Action.SELECT_HOME_VIEW;
            case HOME_CARD_STYLE: return Action.SELECT_HOME_SCREEN;
            case MOVIE_SERVICE: return Action.SELECT_MOVIE_SERVICE;
            case APPS_DOWNLOADS: return Action.DOWNLOAD;
            case GENERAL: return row == 6 ? Action.STORAGE : row == 1 ? Action.THEME_SCREEN : row == 4 ? Action.OPEN_REGION : row == 3 ? Action.LANGUAGE_SCREEN : row == 2 ? Action.SLEEP_TIMER_SCREEN : row == 0 ? Action.ABOUT_SCREEN : Action.MENU_ADJUST;
            case SLEEP_TIMER: return Action.SELECT_SLEEP_TIMER;
            case WIDGETS: return row == 1 ? Action.DATE_SCREEN : row == 0 ? Action.WEATHER_SCREEN : Action.NONE;
            case UPDATES: return row == 0 ? Action.CHECK_UPDATE : row == 1 ? Action.AUTO_UPDATE : Action.NONE;
            case MENU_BUTTONS: return row == buttonCount ? (vpnEnabled ? Action.VPN_PICKER : Action.NONE) : Action.MENU_BUTTON;
            case CITY: return row == 0 ? Action.REGION_TOGGLE : citySetting ? Action.NONE : Action.CITY_PICKER;
            case DATE_TIME: return Action.DATE_TOGGLE;
            case WEATHER: return row == 1 ? Action.CITY_SCREEN : row == 0 ? Action.WEATHER_CHOICE_SCREEN : row == 2 ? Action.TEMPERATURE_SCREEN : Action.NONE;
            case SCREENSAVER: return row == 0 ? Action.DREAM_SCREEN : row == 1 ? Action.SLIDESHOW_SCREEN : row == 5 ? Action.PREVIEW : row >= 2 && row < 5 ? Action.MENU_ADJUST : Action.NONE;
            case TOP_PANEL: return row == 0 ? Action.HOME_SCREEN_MODE_SCREEN : row == 1 ? Action.BUTTON_EDITOR : row == 2 ? Action.DATE_TOGGLE : row == 3 ? Action.WEATHER_SCREEN : Action.NONE;
            case ACCESSIBILITY: return row == 0 || row == 1 ? Action.MENU_ADJUST : row == 2 ? Action.TV_SETTINGS : Action.NONE;
            case OPTIMIZE: return Action.OPTIMIZE_ACTION;
            case RESET: return Action.RESET_CONFIRM;
            case SYSTEM: return row == 0 ? Action.UPDATES_SCREEN : row == 1 ? Action.RESET_SCREEN : row == 2 ? Action.HOME_CHOICE : row == 3 ? Action.RESTART : row == 4 ? Action.OPTIMIZE_SCREEN : Action.NONE;
            default: return Action.NONE;
        }
    }

    public static final class Target {
        public final int screen, row;
        Target(int screen, int row) { this.screen = screen; this.row = row; }
    }

    public static Target back(int screen, int pickFor, int group, int buttonCount) {
        int parent = SettingsScreen.parent(screen, group, pickFor);
        switch (screen) {
            case OPTIMIZE: return new Target(parent, 4);
            case MAIN: return null;
            case PICKER: return new Target(parent, pickFor == PICK_REGION ? 4 : pickFor == PICK_TV ? 2 : pickFor == PICK_CITY ? 1
                    : pickFor == PICK_VPN ? buttonCount : pickFor - 1);
            case MOVIE_SERVICE: case ABOUT: case UPDATES:
            case HOME_SETTINGS: return new Target(parent, 0);
            case WEATHER: return new Target(parent, 3);
            case MEDIA: case MENU_BUTTONS: case RESET: return new Target(parent, 1);
            case DATE_TIME: return new Target(parent, 2);
            case HOME_CHOICE: case SCREENSAVER: case WIDGETS: return new Target(parent, 2);
            case HOME_SCREEN: case HOME_VIEW: return new Target(parent, 0);
            case HOME_CARD_STYLE: return new Target(parent, 1);
            case CATEGORY_EDIT: return new Target(parent, 2);
            case SHELF_EDIT: return new Target(parent, 7);
            case REMOTE_KEYS: return new Target(parent, 4);
            case CITY: return new Target(parent, 1);
            case LANGUAGE: return new Target(parent, 3);
            case SLEEP_TIMER: return new Target(parent, 2);
            case THEME_CHOICE: case SLIDESHOW_STYLE: return new Target(parent, 1);
            case WEATHER_CHOICE: case DREAM_CHOICE: return new Target(parent, 0);
            case TEMPERATURE_CHOICE: return new Target(parent, 2);
            case APPS_DOWNLOADS: return new Target(parent, 6);
            default: return new Target(MAIN, screen == GENERAL ? 0 : screen == ACCESSIBILITY ? 5 : screen == TOP_PANEL ? 8 : screen == SYSTEM ? 9 : 0);
        }
    }
}
