package com.danidu.adbopt

data class OptTask(
    val title: String,
    val desc: String,
    val commands: List<String>,
    val heavy: Boolean = false,
)

data class TaskGroup(val title: String, val tasks: List<OptTask>)

val taskGroups = listOf(
    TaskGroup(
        "⚡ Compile",
        listOf(
            OptTask(
                "Compile reset",
                "අලුතින් පටන් ගන්න (සියල්ල reset)",
                listOf("cmd package compile --reset -a"),
            ),
            OptTask(
                "Full compile (speed-profile)",
                "විනාඩි 5-15ක් යනවා",
                listOf("cmd package compile -m speed-profile -f -a"),
                heavy = true,
            ),
            OptTask(
                "Full compile (speed)",
                "Storage ඉඩ GB 10 ට වැඩි නම් පමණක්",
                listOf("cmd package compile -m speed -f -a"),
                heavy = true,
            ),
            OptTask(
                "Secondary dex compile",
                "Apps වල secondary dex files compile කරනවා",
                listOf("cmd package compile -m speed-profile --secondary-dex -a"),
                heavy = true,
            ),
        )
    ),
    TaskGroup(
        "🧹 Cache සහ Background",
        listOf(
            OptTask(
                "Cache + background clean",
                "Cache මකලා background processes නවත්වනවා",
                listOf("pm trim-caches 999G", "cmd activity kill-all"),
            ),
        )
    ),
    TaskGroup(
        "🎞 Animations",
        listOf(
            OptTask(
                "Animations 0.5x",
                "Animation වේගය දෙගුණයක් කරනවා",
                listOf(
                    "settings put global window_animation_scale 0.5",
                    "settings put global transition_animation_scale 0.5",
                    "settings put global animator_duration_scale 0.5",
                    "settings put global always_finish_activities 0",
                ),
            ),
            OptTask(
                "Animations සාමාන්‍ය (1x)",
                "ආපහු default අගයට",
                listOf(
                    "settings put global window_animation_scale 1",
                    "settings put global transition_animation_scale 1",
                    "settings put global animator_duration_scale 1",
                ),
            ),
        )
    ),
    TaskGroup(
        "📡 Scanning",
        listOf(
            OptTask(
                "Scanning නවත්තන්න",
                "Wi-Fi සහ Bluetooth background scan off",
                listOf(
                    "settings put global wifi_scan_always_enabled 0",
                    "settings put global ble_scan_always_enabled 0",
                ),
            ),
            OptTask(
                "Scanning ආපහු on",
                "Background scan නැවත සක්‍රීය කරනවා",
                listOf(
                    "settings put global wifi_scan_always_enabled 1",
                    "settings put global ble_scan_always_enabled 1",
                ),
            ),
        )
    ),
)

val packageRegex = Regex("[A-Za-z0-9._]+")

fun packageTasks(pkg: String): List<OptTask> = listOf(
    OptTask(
        "Dexopt state බලන්න",
        "Compile වුණාද කියලා පරීක්ෂා කරනවා",
        listOf("dumpsys package $pkg | grep -A3 \"Dexopt state\""),
    ),
    OptTask(
        "Background Restrict",
        "මේ app එක background එකේ run වෙන එක නවත්තනවා",
        listOf(
            "cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore",
            "am set-standby-bucket $pkg restricted",
        ),
    ),
    OptTask(
        "ආපහු සාමාන්‍ය කරන්න",
        "Restrict එක ඉවත් කරනවා",
        listOf(
            "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow",
            "am set-standby-bucket $pkg active",
        ),
    ),
)
