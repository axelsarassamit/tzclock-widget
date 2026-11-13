package dev.axels.tzclock.data

/** Validated per-widget display choices. Unknown saved values preserve the existing look. */
object ClockAppearance {
    val fonts=listOf("jetbrains","manrope","sans","serif")
    val sizes=listOf("small","normal","large","extraLarge")
    val weatherModes=listOf("compact","condition","temperature","hidden")
    fun font(value: String)=value.takeIf { it in fonts } ?: "jetbrains"
    fun size(value: String)=value.takeIf { it in sizes } ?: "normal"
    fun weather(value: String)=value.takeIf { it in weatherModes } ?: "compact"
    fun sizeSp(value: String)=when(size(value)) { "small"->40; "large"->64; "extraLarge"->200; else->52 }
    fun badge(mode: String,icon: String,temperature: String?,condition: String?): String {
        if(weather(mode)=="hidden") return ""
        if(temperature==null) return "Weather unavailable"
        val compact="$icon $temperature".trim()
        return when(weather(mode)) {
            "temperature" -> temperature
            "condition" -> compact+ (condition?.let { " (${when(it) { "Rain"->"Rainy";"Snow"->"Snowy";else->it }})" } ?: "")
            else -> compact
        }
    }
}
