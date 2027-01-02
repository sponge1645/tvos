package io.tvos;

import static io.tvos.settings.SettingsScreen.*;

/** Localized settings text; no drawing, preferences, actions or focus state. */
final class SettingsContent {
    private SettingsContent() { }

    static String screenTitle(int screen, int settingsGroup, int pickFor) {
        return screenTitle(screen, settingsGroup, pickFor, AppLanguage.current());
    }

    static String[] menuLabels(int screen) { return menuLabels(screen, AppLanguage.current()); }

    static String description(int screen, int focus, int pickFor, int settingsGroup, int menuButtonCount) {
        return description(screen, focus, pickFor, settingsGroup, menuButtonCount, AppLanguage.current());
    }

    static String screenTitle(int screen, int settingsGroup, int pickFor, AppLanguage language) {
        switch (screen) {
            case MEDIA: return AppStrings.get(R.string.settings_video_audio, language);
            case MOVIE_SERVICE: return AppStrings.get(R.string.settings_default_service, language);
            case HOME_SCREEN: return AppStrings.get(R.string.settings_home_screen, language);
            case GENERAL: return AppStrings.get(R.string.settings_general, language);
            case SLEEP_TIMER: return AppStrings.get(R.string.settings_sleep_after, language);
            case THEME_CHOICE: return AppStrings.get(R.string.settings_appearance, language);
            case TEMPERATURE_CHOICE: return AppStrings.get(R.string.settings_temperature, language);
            case WEATHER_CHOICE: return AppStrings.get(R.string.settings_weather_view, language);
            case DREAM_CHOICE: return AppStrings.get(R.string.settings_current_selection, language);
            case SLIDESHOW_STYLE: return AppStrings.get(R.string.icloud_slideshow_style, language);
            case WIDGETS: return AppStrings.get(R.string.settings_widgets, language);
            case WEATHER: return AppStrings.get(R.string.settings_weather, language);
            case DATE_TIME: return AppStrings.get(R.string.settings_date, language);
            case OPTIMIZE: return AppStrings.get(R.string.opt_title, language);
            case SYSTEM: return AppStrings.get(R.string.settings_system, language);
            case RESET: return AppStrings.get(R.string.settings_reset, language);
            case TOP_PANEL: return AppStrings.get(R.string.settings_menu_bar, language);
            case ACCESSIBILITY: return AppStrings.get(R.string.settings_accessibility, language);
            case APPS_DOWNLOADS: return AppStrings.get(R.string.settings_apps, language);
            case MENU_BUTTONS: return AppStrings.get(R.string.settings_buttons, language);
            case UPDATES: return AppStrings.get(R.string.settings_software_updates, language);
            case ABOUT: return AppStrings.get(R.string.settings_about, language);
            case SCREENSAVER: return AppStrings.get(R.string.settings_screen_saver, language);
            case HOME_CHOICE: return AppStrings.get(R.string.settings_default_launcher, language);
            case CITY: return AppStrings.get(R.string.settings_city, language);
            case LANGUAGE: return AppStrings.get(R.string.settings_language, language);
            case HOME_SETTINGS: return settingsGroup == SYSTEM ? (AppStrings.get(R.string.settings_categories, language)) : (AppStrings.get(R.string.settings_general, language));
            case REMOTE_KEYS: return AppStrings.get(R.string.settings_remotes_and_devices, language);
            case SHELF_EDIT: return "Dock";
            case HOME_VIEW: return AppStrings.get(R.string.settings_home_view, language);
            case HOME_CARD_STYLE: return AppStrings.get(R.string.settings_home_card_style, language);
            case CATEGORY_EDIT: return AppStrings.get(R.string.settings_categories, language);
            case PICKER: return pickFor == PICK_REGION ? AppStrings.get(R.string.settings_region, language) : pickFor == PICK_TV ? AppStrings.get(R.string.settings_tv_provider, language) : pickFor == PICK_VPN ? AppStrings.get(R.string.settings_vpn, language) : pickFor == PICK_CITY ? (AppStrings.get(R.string.settings_city, language)) : (AppStrings.get(R.string.settings_choose_app, language));
            default: return AppStrings.get(R.string.settings_settings, language);
        }
    }

    static String[] menuLabels(int screen, AppLanguage language) {
        switch (screen) {
            case MEDIA: return new String[] {AppStrings.get(R.string.settings_default_service, language), AppStrings.get(R.string.settings_navigation_clicks, language), AppStrings.get(R.string.settings_tv_provider, language)};
            case LANGUAGE: return new String[] {AppLanguage.RUSSIAN.nativeName, AppLanguage.ENGLISH.nativeName};
            case MOVIE_SERVICE: return MovieService.labels(language);
            case HOME_CARD_STYLE: return new String[] {AppStrings.get(R.string.home_continue_watching, language), AppStrings.get(R.string.settings_home_recommendations, language)};
            case HOME_VIEW: return new String[] {AppStrings.get(R.string.settings_home_collection, language), AppStrings.get(R.string.settings_home_tvos, language)};
            case HOME_SCREEN: return new String[] {AppStrings.get(R.string.settings_home_view, language), AppStrings.get(R.string.settings_home_card_style, language), AppStrings.get(R.string.settings_categories, language)};
            case GENERAL: return new String[] {AppStrings.get(R.string.settings_about, language), AppStrings.get(R.string.settings_appearance, language), AppStrings.get(R.string.settings_sleep_after, language), AppStrings.get(R.string.settings_language, language), AppStrings.get(R.string.settings_region, language), AppStrings.get(R.string.settings_time_format, language), AppStrings.get(R.string.storage_manage, language)};
            case SLEEP_TIMER: return new String[] {AppStrings.get(R.string.settings_sleep_5, language), AppStrings.get(R.string.settings_sleep_10, language), AppStrings.get(R.string.settings_sleep_15, language), AppStrings.get(R.string.settings_sleep_30, language), AppStrings.get(R.string.settings_sleep_60, language), AppStrings.get(R.string.settings_sleep_120, language), AppStrings.get(R.string.settings_sleep_240, language)};
            case THEME_CHOICE: return new String[] {AppStrings.get(R.string.settings_automatic, language), AppStrings.get(R.string.settings_light, language), AppStrings.get(R.string.settings_dark, language)};
            case TEMPERATURE_CHOICE: return new String[] {AppStrings.get(R.string.settings_automatic, language), "°C", "°F"};
            case WEATHER_CHOICE: return new String[] {AppStrings.get(R.string.settings_weather_none, language), AppStrings.get(R.string.settings_weather_home, language), AppStrings.get(R.string.settings_weather_bottom, language), AppStrings.get(R.string.settings_weather_both, language)};
            case DREAM_CHOICE: return new String[] {"Aerial", "Google", "National Geographic", AppStrings.get(R.string.icloud_photos, language)};
            case SLIDESHOW_STYLE: return new String[] {"Ken Burns", AppStrings.get(R.string.icloud_classic, language), AppStrings.get(R.string.icloud_slide, language)};
            case WIDGETS: return new String[] {AppStrings.get(R.string.settings_weather, language), AppStrings.get(R.string.settings_date, language)};
            case DATE_TIME: return new String[] {AppStrings.get(R.string.settings_show_in_menu_bar, language)};
            case WEATHER: return new String[] {AppStrings.get(R.string.settings_weather_view, language), AppStrings.get(R.string.settings_city, language), AppStrings.get(R.string.settings_temperature, language)};
            case UPDATES: return new String[] {AppStrings.get(R.string.settings_update_software, language), AppStrings.get(R.string.settings_automatically_update, language)};
            case SYSTEM: return new String[] {AppStrings.get(R.string.settings_software_updates, language), AppStrings.get(R.string.settings_reset, language), AppStrings.get(R.string.settings_default_launcher, language), AppStrings.get(R.string.settings_restart_tvos, language), AppStrings.get(R.string.opt_title, language)};
            case OPTIMIZE: return new String[] {AppStrings.get(R.string.opt_quick, language),
                    AppStrings.get(R.string.settings_clear_cache, language),
                    AppStrings.get(R.string.opt_kill, language), AppStrings.get(R.string.opt_apps, language),
                    AppStrings.get(R.string.opt_scan, language), AppStrings.get(R.string.opt_quiet, language),
                    AppStrings.get(R.string.opt_size, language), AppStrings.get(R.string.opt_services, language),
                    AppStrings.get(R.string.opt_undo, language), AppStrings.get(R.string.perf_title, language)};
            case RESET: return new String[] {AppStrings.get(R.string.settings_clear_cache, language), AppStrings.get(R.string.settings_reset_tvos, language)};
            case TOP_PANEL: return new String[] {AppStrings.get(R.string.settings_home_screen, language), AppStrings.get(R.string.settings_buttons, language), AppStrings.get(R.string.settings_date, language), AppStrings.get(R.string.settings_weather, language)};
            case APPS_DOWNLOADS: return new String[] {AppStrings.get(R.string.settings_download_airplay, language), AppStrings.get(R.string.settings_download_apple_music, language), AppStrings.get(R.string.settings_download_tizentube, language), AppStrings.get(R.string.settings_download_incy, language), AppStrings.get(R.string.settings_download_happ, language), AppStrings.get(R.string.settings_download_seena, language), AppStrings.get(R.string.settings_download_lampa, language), AppStrings.get(R.string.settings_download_kinopub, language), AppStrings.get(R.string.settings_download_zonafree, language)};
            case ACCESSIBILITY: return new String[] {AppStrings.get(R.string.settings_reduce_transparency, language), AppStrings.get(R.string.settings_reduce_motion, language), AppStrings.get(R.string.settings_tv_settings, language)};
            case CITY: return new String[] {AppStrings.get(R.string.settings_automatic_value, language), AppStrings.get(R.string.settings_manual, language)};
            case SCREENSAVER: return new String[] {AppStrings.get(R.string.settings_current_selection, language), AppStrings.get(R.string.icloud_slideshow_style, language), AppStrings.get(R.string.settings_show_clock, language), AppStrings.get(R.string.settings_show_location, language), AppStrings.get(R.string.settings_show_weather, language), AppStrings.get(R.string.settings_preview, language)};
            case ABOUT: return new String[] {AppStrings.get(R.string.settings_name, language), AppStrings.get(R.string.settings_model, language), AppStrings.get(R.string.settings_serial_number, language), "tvOS", AppStrings.get(R.string.settings_os, language), AppStrings.get(R.string.settings_resolution, language), AppStrings.get(R.string.settings_wi_fi_network_name, language), AppStrings.get(R.string.settings_ip_address, language), AppStrings.get(R.string.settings_signal_strength, language)};
            default: return new String[] {AppStrings.get(R.string.settings_general, language), AppStrings.get(R.string.settings_video_audio, language), AppStrings.get(R.string.settings_screen_saver, language), "AirPlay", AppStrings.get(R.string.settings_remotes_and_devices, language), AppStrings.get(R.string.settings_accessibility, language), AppStrings.get(R.string.settings_apps, language), "Dock", AppStrings.get(R.string.settings_menu_bar, language), AppStrings.get(R.string.settings_system, language), AppStrings.get(R.string.settings_sleep_now, language)};
        }
    }

    static String description(int screen, int focus, int pickFor, int settingsGroup,
                          int menuButtonCount, AppLanguage language) {
        String info = null;
        switch (screen) {
            case MAIN:
                if (focus == 3) info = AppStrings.get(R.string.settings_help_airplay, language);
                else if (focus == 7) info = AppStrings.get(R.string.settings_help_dock, language);
                break;
            case MOVIE_SERVICE:
                info = AppStrings.get(R.string.settings_help_default_service, language);
                break;
            case HOME_SCREEN: return AppStrings.get(R.string.settings_home_screen_help, language);
            case HOME_VIEW: case HOME_CARD_STYLE: return AppStrings.get(R.string.settings_home_view_help, language);
            case CITY: return AppStrings.get(R.string.settings_help_auto_region, language);
            case UPDATES: return focus == 1 ? AppStrings.get(R.string.settings_auto_update_help, language) : null;
            case MEDIA: return focus == 0 ? AppStrings.get(R.string.settings_help_default_service, language) : null;
            case GENERAL:
                if (focus == 6) return AppStrings.get(R.string.storage_hint, language);
                if (focus == 4) info = AppStrings.get(R.string.settings_help_country, language);
                else if (focus == 2) info = AppStrings.get(R.string.settings_sleep_help, language);

                break;
            case SLEEP_TIMER: return AppStrings.get(R.string.settings_sleep_help, language);
            case DREAM_CHOICE: return focus == 3 ? AppStrings.get(R.string.icloud_setup_help, language) : null;
            case SLIDESHOW_STYLE: return AppStrings.get(R.string.icloud_style_help, language);
            case SCREENSAVER:
                if (focus == 1) return AppStrings.get(R.string.icloud_style_help, language);
                if (focus == 4) info = AppStrings.get(R.string.settings_help_weather_city, language);
                break;
            case APPS_DOWNLOADS:
                info = appDownloadDescription(focus, language);
                break;
            case HOME_CHOICE:
                info = AppStrings.get(R.string.settings_help_launcher, language);
                break;
            case CATEGORY_EDIT:
                info = AppStrings.get(R.string.settings_help_categories, language);
                break;
            case SHELF_EDIT:
                info = AppStrings.get(R.string.settings_help_dock_editor, language);
                break;
            case PICKER:
                info = pickFor == PICK_REGION ? AppStrings.get(R.string.settings_help_country, language) : pickFor == PICK_CITY
                        ? AppStrings.get(R.string.settings_help_region, language)
                        : AppStrings.get(R.string.settings_help_picker, language);
                break;
            case HOME_SETTINGS:
                info = AppStrings.get(R.string.settings_help_value_controls, language);
                if (screen == HOME_SETTINGS && settingsGroup == SYSTEM)
                    info = AppStrings.get(R.string.settings_help_sections, language);
                break;
            case TOP_PANEL:
                if (focus == 2) return AppStrings.get(R.string.settings_date_home_help, language);
                if (focus == 0) return AppStrings.get(R.string.settings_home_screen_help, language);
                if (focus == 1) info = AppStrings.get(R.string.settings_help_menu_buttons, language);
                break;
            case MENU_BUTTONS:
                info = focus == menuButtonCount
                        ? AppStrings.get(R.string.settings_help_vpn_app, language)
                        : AppStrings.get(R.string.settings_help_button_editor, language);
                break;
            case SYSTEM: return focus == 4 ? AppStrings.get(R.string.opt_intro, language) : null;
            case OPTIMIZE: return optimizerHelp(focus, language);
            case RESET:
                info = AppStrings.get(R.string.settings_help_reset, language);
                break;
            case REMOTE_KEYS:
                info = AppStrings.get(focus == REMOTE_ADVANCED_ROW ? R.string.settings_remote_gesture_help
                        : focus == REMOTE_ACCESSIBILITY_ROW ? R.string.remote_connection_hint : R.string.settings_help_remote, language);
                break;
        }
        return info;
    }

    private static final int[] OPT_HELP = {R.string.opt_quick_help, R.string.opt_clean_help,
            R.string.opt_kill_help, R.string.opt_apps_help, R.string.opt_scan_help, R.string.opt_quiet_help,
            R.string.opt_size_help, R.string.opt_services_help, R.string.opt_undo_help, R.string.perf_help};

    private static String optimizerHelp(int row, AppLanguage language) {
        return row < 0 || row >= OPT_HELP.length ? null : AppStrings.get(OPT_HELP[row], language);
    }

    static String weatherDescription(boolean top, boolean bottom, AppLanguage language) {
        return AppStrings.get(top && bottom ? R.string.settings_weather_both_help
                : bottom ? R.string.settings_weather_bottom_help
                : top ? R.string.settings_weather_home_help : R.string.settings_weather_none_help, language);
    }

    private static String appDownloadDescription(int index, AppLanguage language) {
        switch (index) {
            case 0: return AppStrings.get(R.string.settings_app_airplay_description, language);
            case 1: return AppStrings.get(R.string.settings_app_music_description, language);
            case 2: return AppStrings.get(R.string.settings_app_tizentube_description, language);
            case 3: return AppStrings.get(R.string.settings_app_incy_description, language);
            case 4: return AppStrings.get(R.string.settings_app_happ_description, language);
            case 5: return AppStrings.get(R.string.settings_app_seena_description, language);
            case 6: return AppStrings.get(R.string.settings_app_lampa_description, language);
            case 7: return AppStrings.get(R.string.settings_app_kinopub_description, language);
            case 8: return AppStrings.get(R.string.settings_app_zonafree_description, language);
            default: return null;
        }
    }

}
