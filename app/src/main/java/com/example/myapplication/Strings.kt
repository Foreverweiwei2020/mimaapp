package com.example.myapplication

import android.content.Context
import androidx.annotation.StringRes
import com.example.myapplication.R

object Strings {
    @StringRes
    fun getResId(name: String): Int {
        return when (name) {
            "app_name" -> R.string.app_name
            "tab_password" -> R.string.tab_password
            "tab_discover" -> R.string.tab_discover
            "tab_mine" -> R.string.tab_mine
            "banner_title" -> R.string.banner_title
            "action_settings" -> R.string.action_settings
            "action_import" -> R.string.action_import
            "action_export" -> R.string.action_export
            "search_placeholder" -> R.string.search_placeholder
            "search_clear" -> R.string.search_clear
            "search_cancel" -> R.string.search_cancel
            "empty_no_accounts" -> R.string.empty_no_accounts
            "empty_no_accounts_hint" -> R.string.empty_no_accounts_hint
            "empty_no_results" -> R.string.empty_no_results
            "empty_no_results_hint" -> R.string.empty_no_results_hint
            "empty_category_empty" -> R.string.empty_category_empty
            "screen_add_account" -> R.string.screen_add_account
            "screen_add_account_hint" -> R.string.screen_add_account_hint
            "screen_edit_account" -> R.string.screen_edit_account
            "action_back" -> R.string.action_back
            "field_account_name" -> R.string.field_account_name
            "field_account_name_hint" -> R.string.field_account_name_hint
            "field_username" -> R.string.field_username
            "field_username_hint" -> R.string.field_username_hint
            "field_password" -> R.string.field_password
            "field_password_hint" -> R.string.field_password_hint
            "action_show_password" -> R.string.action_show_password
            "action_hide_password" -> R.string.action_hide_password
            "action_generate_password" -> R.string.action_generate_password
            "field_category" -> R.string.field_category
            "field_notes" -> R.string.field_notes
            "field_notes_hint" -> R.string.field_notes_hint
            "field_color" -> R.string.field_color
            "action_save" -> R.string.action_save
            "action_save_changes" -> R.string.action_save_changes
            "validation_fill_required" -> R.string.validation_fill_required
            "toast_account_saved" -> R.string.toast_account_saved
            "toast_account_updated" -> R.string.toast_account_updated
            "password_placeholder" -> R.string.password_placeholder
            "action_copy" -> R.string.action_copy
            "action_copy_account" -> R.string.action_copy_account
            "action_copy_password" -> R.string.action_copy_password
            "action_view" -> R.string.action_view
            "action_view_password" -> R.string.action_view_password
            "action_edit" -> R.string.action_edit
            "action_delete" -> R.string.action_delete
            "action_favorite" -> R.string.action_favorite
            "action_unfavorite" -> R.string.action_unfavorite
            "action_collapse" -> R.string.action_collapse
            "action_expand" -> R.string.action_expand
            "toast_copied_username" -> R.string.toast_copied_username
            "toast_copied_password" -> R.string.toast_copied_password
            "toast_password_copied_confirm" -> R.string.toast_password_copied_confirm
            "dialog_delete_title" -> R.string.dialog_delete_title
            "dialog_delete_message" -> R.string.dialog_delete_message
            "suggested_category_social" -> R.string.suggested_category_social
            "suggested_category_finance" -> R.string.suggested_category_finance
            "suggested_category_work" -> R.string.suggested_category_work
            "suggested_category_shopping" -> R.string.suggested_category_shopping
            "suggested_category_entertainment" -> R.string.suggested_category_entertainment
            "suggested_category_learning" -> R.string.suggested_category_learning
            "suggested_category_travel" -> R.string.suggested_category_travel
            "suggested_category_health" -> R.string.suggested_category_health
            "suggested_category_other" -> R.string.suggested_category_other
            "category_all" -> R.string.category_all
            "category_default" -> R.string.category_default
            "category_social" -> R.string.category_social
            "category_finance" -> R.string.category_finance
            "category_work" -> R.string.category_work
            "category_shopping" -> R.string.category_shopping
            "category_entertainment" -> R.string.category_entertainment
            "category_learning" -> R.string.category_learning
            "category_other" -> R.string.category_other
            "dialog_add_category_title" -> R.string.dialog_add_category_title
            "field_category_name_hint" -> R.string.field_category_name_hint
            "label_suggested_categories" -> R.string.label_suggested_categories
            "action_add" -> R.string.action_add
            "dialog_password_generator_title" -> R.string.dialog_password_generator_title
            "action_regenerate" -> R.string.action_regenerate
            "toast_password_copied" -> R.string.toast_password_copied
            "label_password_length" -> R.string.label_password_length
            "toggle_uppercase" -> R.string.toggle_uppercase
            "toggle_lowercase" -> R.string.toggle_lowercase
            "toggle_digits" -> R.string.toggle_digits
            "toggle_special" -> R.string.toggle_special
            "action_use_password" -> R.string.action_use_password
            "password_strength" -> R.string.password_strength
            "strength_weak" -> R.string.strength_weak
            "strength_fair" -> R.string.strength_fair
            "strength_good" -> R.string.strength_good
            "strength_strong" -> R.string.strength_strong
            "strength_very_strong" -> R.string.strength_very_strong
            "screen_settings" -> R.string.screen_settings
            "settings_appearance" -> R.string.settings_appearance
            "settings_theme_mode" -> R.string.settings_theme_mode
            "theme_system" -> R.string.theme_system
            "theme_light" -> R.string.theme_light
            "theme_dark" -> R.string.theme_dark
            "settings_security" -> R.string.settings_security
            "settings_biometric_unlock" -> R.string.settings_biometric_unlock
            "settings_biometric_subtitle" -> R.string.settings_biometric_subtitle
            "settings_category_management" -> R.string.settings_category_management
            "settings_my_categories" -> R.string.settings_my_categories
            "settings_categories_count" -> R.string.settings_categories_count
            "settings_about" -> R.string.settings_about
            "settings_version" -> R.string.settings_version
            "version_number" -> R.string.version_number
            "dialog_select_theme_title" -> R.string.dialog_select_theme_title
            "gesture_setup_first" -> R.string.gesture_setup_first
            "gesture_setup_confirm" -> R.string.gesture_setup_confirm
            "gesture_verify" -> R.string.gesture_verify
            "gesture_biometric_title" -> R.string.gesture_biometric_title
            "gesture_biometric_subtitle" -> R.string.gesture_biometric_subtitle
            "gesture_biometric_use_gesture" -> R.string.gesture_biometric_use_gesture
            "gesture_biometric_failed" -> R.string.gesture_biometric_failed
            "gesture_too_short" -> R.string.gesture_too_short
            "gesture_mismatch" -> R.string.gesture_mismatch
            "gesture_wrong" -> R.string.gesture_wrong
            "gesture_wrong_attempts" -> R.string.gesture_wrong_attempts
            "gesture_attempts_remaining" -> R.string.gesture_attempts_remaining
            "gesture_locked_out" -> R.string.gesture_locked_out
            "gesture_forgot_gesture" -> R.string.gesture_forgot_gesture
            "gesture_forgot_dialog_title" -> R.string.gesture_forgot_dialog_title
            "gesture_forgot_dialog_message" -> R.string.gesture_forgot_dialog_message
            "gesture_forgot_reset" -> R.string.gesture_forgot_reset
            "action_use_biometric" -> R.string.action_use_biometric
            "dialog_export_success_title" -> R.string.dialog_export_success_title
            "dialog_export_success_message" -> R.string.dialog_export_success_message
            "dialog_export_account_count" -> R.string.dialog_export_account_count
            "action_share" -> R.string.action_share
            "action_close" -> R.string.action_close
            "settings_ftp" -> R.string.settings_ftp
            "settings_ftp_subtitle" -> R.string.settings_ftp_subtitle
            "dialog_ftp_config_title" -> R.string.dialog_ftp_config_title
            "field_ftp_host" -> R.string.field_ftp_host
            "field_ftp_host_hint" -> R.string.field_ftp_host_hint
            "field_ftp_port" -> R.string.field_ftp_port
            "field_ftp_username" -> R.string.field_ftp_username
            "field_ftp_username_hint" -> R.string.field_ftp_username_hint
            "field_ftp_password" -> R.string.field_ftp_password
            "field_ftp_password_hint" -> R.string.field_ftp_password_hint
            "field_ftp_remote_path" -> R.string.field_ftp_remote_path
            "field_ftp_remote_path_hint" -> R.string.field_ftp_remote_path_hint
            "action_test_connection" -> R.string.action_test_connection
            "dialog_ftp_test_success" -> R.string.dialog_ftp_test_success
            "dialog_ftp_test_failed" -> R.string.dialog_ftp_test_failed
            "settings_ftp_enabled" -> R.string.settings_ftp_enabled
            "settings_ftp_enabled_subtitle" -> R.string.settings_ftp_enabled_subtitle
            "settings_ftp_cloud_list" -> R.string.settings_ftp_cloud_list
            "settings_ftp_cloud_list_subtitle" -> R.string.settings_ftp_cloud_list_subtitle
            "action_refresh" -> R.string.action_refresh
            "action_download" -> R.string.action_download
            "settings_ftp_cloud_empty" -> R.string.settings_ftp_cloud_empty
            "dialog_ftp_download_success" -> R.string.dialog_ftp_download_success
            "dialog_ftp_download_failed" -> R.string.dialog_ftp_download_failed
            "dialog_restore_cloud_title" -> R.string.dialog_restore_cloud_title
            "dialog_restore_cloud_message" -> R.string.dialog_restore_cloud_message
            else -> R.string.app_name
        }
    }

    fun get(context: Context, name: String): String {
        return context.getString(getResId(name))
    }

    fun get(context: Context, name: String, vararg args: Any): String {
        return context.getString(getResId(name), *args)
    }
}
