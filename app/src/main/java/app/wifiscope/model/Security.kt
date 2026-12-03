package app.wifiscope.model

/**
 * Simplified security level, from weakest to strongest (enum order matters:
 * we pick the *strongest* the AP advertises).
 */
enum class Security(val label: String) {
    OPEN("Open"),
    WEP("WEP"),
    WPA("WPA"),
    WPA2("WPA2"),
    WPA3("WPA3"),
    ;

    val isWeak: Boolean get() = this <= WEP

    companion object {
        /**
         * Android describes security as a "capabilities" string such as
         * "[WPA2-PSK-CCMP][RSN-SAE-CCMP][ESS][WPS]". We look for key tokens.
         *  - SAE / OWE / SUITE_B  → WPA3 family
         *  - RSN or WPA2          → WPA2
         *  - WPA                  → WPA (original, weak-ish)
         *  - WEP                  → WEP (broken)
         */
        fun fromCapabilities(capabilities: String): Security {
            val caps = capabilities.uppercase()
            return when {
                "SAE" in caps || "OWE" in caps || "SUITE_B" in caps || "SUITE-B" in caps -> WPA3
                "RSN" in caps || "WPA2" in caps -> WPA2
                "WPA" in caps -> WPA
                "WEP" in caps -> WEP
                else -> OPEN
            }
        }
    }
}
