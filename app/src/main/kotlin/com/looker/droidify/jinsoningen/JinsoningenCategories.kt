/*
 * 白い熊 人造人間 (shiroikuma-jinsoningen) fork: an icon and a colour for every category.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.looker.droidify.jinsoningen

import androidx.annotation.DrawableRes
import com.looker.droidify.R

/** What a category's chip looks like. The colour says its kind, see the `KIND_` roles. */
internal class CategoryLook(@param:DrawableRes val icon: Int, val kind: ColorRole)

/**
 * The categories of the F-Droid index as `config/categories.yml` in fdroiddata names them, and the
 * ones older or other repositories still use. A name that is not here gets the general icon.
 */
internal object JinsoningenCategories {

    fun look(name: String): CategoryLook = looks[name] ?: fallback

    private val fallback = CategoryLook(R.drawable.ic_fl_category, ColorRole.KIND_TOOLS)

    private val looks: Map<String, CategoryLook> = buildMap {
        fun kind(role: ColorRole, vararg icons: Pair<String, Int>) =
            icons.forEach { (name, icon) -> put(name, CategoryLook(icon, role)) }

        kind(
            ColorRole.KIND_WORDS,
            "AI Chat" to R.drawable.ic_fl_forum,
            "Bookmark" to R.drawable.ic_fl_bookmark,
            "Contact" to R.drawable.ic_fl_contacts,
            "Ebook Reader" to R.drawable.ic_fl_auto_stories,
            "Email" to R.drawable.ic_fl_mail,
            "Forum" to R.drawable.ic_fl_forum,
            "Lyrics" to R.drawable.ic_fl_lyrics,
            "Messaging" to R.drawable.ic_fl_chat,
            "News" to R.drawable.ic_fl_newspaper,
            "Note" to R.drawable.ic_fl_note,
            "OCR" to R.drawable.ic_fl_document_scanner,
            "Phone & SMS" to R.drawable.ic_fl_phone,
            "Reading" to R.drawable.ic_fl_menu_book,
            "Religion" to R.drawable.ic_fl_church,
            "Social Network" to R.drawable.ic_fl_groups,
            "Speech Recognizer" to R.drawable.ic_fl_mic,
            "Text Editor" to R.drawable.ic_fl_edit,
            "Text to Speech" to R.drawable.ic_fl_record_voice_over,
            "Translation & Dictionary" to R.drawable.ic_fl_translate,
            "Voice & Video Chat" to R.drawable.ic_fl_videocam,
            "Writing" to R.drawable.ic_fl_edit_note,
        )
        kind(
            ColorRole.KIND_SYSTEM,
            "Accessibility" to R.drawable.ic_fl_accessibility_new,
            "App Manager" to R.drawable.ic_fl_apps,
            "App Store & Updater" to R.drawable.ic_fl_storefront,
            "Automation" to R.drawable.ic_fl_bolt,
            "Battery" to R.drawable.ic_fl_battery_full,
            "Clipboard" to R.drawable.ic_fl_content_paste,
            "Code & Forge" to R.drawable.ic_fl_code,
            "Development" to R.drawable.ic_fl_code,
            "Digital Wellbeing" to R.drawable.ic_fl_hourglass_bottom,
            "Emulator" to R.drawable.ic_fl_smart_toy,
            "File Encryption & Vault" to R.drawable.ic_fl_lock,
            "File Manager" to R.drawable.ic_fl_folder_open,
            "Icon Pack" to R.drawable.ic_fl_palette,
            "Keyboard & IME" to R.drawable.ic_fl_keyboard,
            "Launcher" to R.drawable.ic_fl_home,
            "Notification" to R.drawable.ic_fl_notifications,
            "Password & 2FA" to R.drawable.ic_fl_password,
            "Remote Controller" to R.drawable.ic_fl_settings_remote,
            "Security" to R.drawable.ic_fl_security,
            "System" to R.drawable.ic_fl_settings,
            "Text Encryption" to R.drawable.ic_fl_lock,
            "Theming" to R.drawable.ic_fl_palette,
            "Volume" to R.drawable.ic_fl_volume_up,
            "Wallpaper" to R.drawable.ic_fl_wallpaper,
            "Xposed" to R.drawable.ic_fl_extension,
        )
        kind(
            ColorRole.KIND_NET,
            "Browser" to R.drawable.ic_fl_public,
            "Cloud Storage & File Sync" to R.drawable.ic_fl_cloud,
            "Connectivity" to R.drawable.ic_fl_cable,
            "DNS & Hosts" to R.drawable.ic_fl_dns,
            "Download" to R.drawable.ic_fl_download,
            "File Transfer" to R.drawable.ic_fl_swap_horiz,
            "Firewall" to R.drawable.ic_fl_local_fire_department,
            "Internet" to R.drawable.ic_fl_language,
            "Network Analyzer" to R.drawable.ic_fl_lan,
            "Push" to R.drawable.ic_fl_send,
            "Remote Access" to R.drawable.ic_fl_desktop_windows,
            "VPN & Proxy" to R.drawable.ic_fl_vpn_key,
        )
        kind(
            ColorRole.KIND_PLAY,
            "Action Game" to R.drawable.ic_fl_sports_esports,
            "Ambient Sound" to R.drawable.ic_fl_graphic_eq,
            "Audiobook" to R.drawable.ic_fl_headphones,
            "Board Game" to R.drawable.ic_fl_casino,
            "Camera" to R.drawable.ic_fl_photo_camera,
            "Card Game" to R.drawable.ic_fl_casino,
            "Cast" to R.drawable.ic_fl_cast,
            "Casual Game" to R.drawable.ic_fl_sports_esports,
            "Dice" to R.drawable.ic_fl_casino,
            "Draw" to R.drawable.ic_fl_brush,
            "Educational Game" to R.drawable.ic_fl_school,
            "Gallery" to R.drawable.ic_fl_photo_library,
            "Game Helper" to R.drawable.ic_fl_extension,
            "Games" to R.drawable.ic_fl_sports_esports,
            "Graphics" to R.drawable.ic_fl_brush,
            "Local Media Player" to R.drawable.ic_fl_play_circle,
            "Multimedia" to R.drawable.ic_fl_perm_media,
            "Music Practice Tool" to R.drawable.ic_fl_piano,
            "Online Media Player" to R.drawable.ic_fl_live_tv,
            "Party Game" to R.drawable.ic_fl_groups,
            "Platformer Game" to R.drawable.ic_fl_directions_run,
            "Podcast" to R.drawable.ic_fl_podcasts,
            "Puzzle Game" to R.drawable.ic_fl_extension,
            "Radio" to R.drawable.ic_fl_radio,
            "Recorder" to R.drawable.ic_fl_mic,
            "Role-Playing Game" to R.drawable.ic_fl_sports_esports,
            "Shooter Game" to R.drawable.ic_fl_sports_esports,
            "Sport Game" to R.drawable.ic_fl_sports_soccer,
            "Strategy Game" to R.drawable.ic_fl_extension,
            "Visual Novel" to R.drawable.ic_fl_auto_stories,
            "Word Game" to R.drawable.ic_fl_abc,
        )
        kind(
            ColorRole.KIND_TOOLS,
            "Alarm Clock" to R.drawable.ic_fl_alarm,
            "Calculator" to R.drawable.ic_fl_calculate,
            "Calendar & Agenda" to R.drawable.ic_fl_calendar_month,
            "Clock" to R.drawable.ic_fl_schedule,
            "Covid" to R.drawable.ic_fl_coronavirus,
            "Diet" to R.drawable.ic_fl_restaurant,
            "Emergency Action" to R.drawable.ic_fl_emergency,
            "Finance Manager" to R.drawable.ic_fl_payments,
            "Flashlight" to R.drawable.ic_fl_flashlight_on,
            "Food" to R.drawable.ic_fl_restaurant,
            "Habit Tracker" to R.drawable.ic_fl_event_repeat,
            "Health Manager" to R.drawable.ic_fl_favorite,
            "Inventory" to R.drawable.ic_fl_inventory_2,
            "Location Tracker & Sharer" to R.drawable.ic_fl_location_on,
            "Market & Price" to R.drawable.ic_fl_show_chart,
            "Medication" to R.drawable.ic_fl_medication,
            "Meditation" to R.drawable.ic_fl_self_improvement,
            "Mental Health" to R.drawable.ic_fl_psychology,
            "Money" to R.drawable.ic_fl_payments,
            "Navigation" to R.drawable.ic_fl_navigation,
            "Office" to R.drawable.ic_fl_file_present,
            "Pass Wallet" to R.drawable.ic_fl_wallet,
            "Public Transport" to R.drawable.ic_fl_directions_bus,
            "Recipe Manager" to R.drawable.ic_fl_receipt_long,
            "Schedule" to R.drawable.ic_fl_event,
            "Science & Education" to R.drawable.ic_fl_science,
            "Shopping List" to R.drawable.ic_fl_shopping_cart,
            "Sports & Health" to R.drawable.ic_fl_fitness_center,
            "Stopwatch" to R.drawable.ic_fl_timer,
            "Task" to R.drawable.ic_fl_task_alt,
            "Time" to R.drawable.ic_fl_schedule,
            "Time Tracker" to R.drawable.ic_fl_timer,
            "Timer" to R.drawable.ic_fl_hourglass_bottom,
            "Unit Convertor" to R.drawable.ic_fl_straighten,
            "Wallet" to R.drawable.ic_fl_wallet,
            "Weather" to R.drawable.ic_fl_wb_sunny,
            "Workout" to R.drawable.ic_fl_fitness_center,
        )
    }
}
