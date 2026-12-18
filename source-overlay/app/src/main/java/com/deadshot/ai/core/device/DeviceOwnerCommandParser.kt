package com.deadshot.ai.core.device

enum class DeviceOwnerCommand {
    BACK,
    HOME,
    RECENTS,
    NOTIFICATIONS,
    QUICK_SETTINGS,
    INSPECT_SCREEN
}

/**
 * Exact, owner-authored command allowlist. It intentionally does not infer
 * device actions from ordinary questions, quoted text or model-generated plans.
 */
object DeviceOwnerCommandParser {
    private val aliases = mapOf(
        DeviceOwnerCommand.BACK to setOf(
            "deadshot go back", "deadshot press back", "deadshot back", "phone: back",
            "ডেডশট পিছনে যাও", "ডেডশট ব্যাক"
        ),
        DeviceOwnerCommand.HOME to setOf(
            "deadshot go home", "deadshot home screen", "phone: home",
            "ডেডশট হোমে যাও", "ডেডশট হোম স্ক্রিনে যাও"
        ),
        DeviceOwnerCommand.RECENTS to setOf(
            "deadshot open recents", "deadshot open recent apps", "phone: recents",
            "ডেডশট রিসেন্ট অ্যাপস খোলো", "ডেডশট সাম্প্রতিক অ্যাপ খোলো"
        ),
        DeviceOwnerCommand.NOTIFICATIONS to setOf(
            "deadshot open notifications", "deadshot show notifications", "phone: notifications",
            "ডেডশট নোটিফিকেশন খোলো", "ডেডশট নোটিফিকেশন দেখাও"
        ),
        DeviceOwnerCommand.QUICK_SETTINGS to setOf(
            "deadshot open quick settings", "phone: quick settings",
            "ডেডশট কুইক সেটিংস খোলো"
        ),
        DeviceOwnerCommand.INSPECT_SCREEN to setOf(
            "deadshot inspect screen", "deadshot read current screen", "phone: inspect screen",
            "ডেডশট স্ক্রিন দেখো", "ডেডশট স্ক্রিনে কী আছে বলো", "ডেডশট বর্তমান স্ক্রিন পড়ো"
        )
    )

    fun parse(ownerMessage: String): DeviceOwnerCommand? {
        val normalized = ownerMessage
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .replace(Regex("^(deadshot|ডেডশট)[,،]+\\s*"), "$1 ")
            .trim()
            .trimEnd('.', '!', '?', '।')
        return aliases.entries.firstOrNull { normalized in it.value }?.key
    }
}
