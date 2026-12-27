package com.iqoo.myemu

data class EmuConfig(
    val winePrefix: String,
    val rootfsDir: String,
    val exePath: String,
    val resolution: String = "1280x720",
    val dxvkHud: String = "fps,gpuload",
    val useTurnip: Boolean = true,
    val box64DynarecFastNan: Int = 1,
    val box64DynarecSafeFlags: Int = 1,
    val box64DynarecStrongMem: Int = 1
) {
    fun toEnvMap(nativeLibDir: String): Map<String, String> {
        val env = mutableMapOf(
            "HOME" to rootfsDir,
            "WINEPREFIX" to winePrefix,
            "WINEDEBUG" to "-all",
            "DXVK_HUD" to dxvkHud,
            "DXVK_ASYNC" to "1",
            "BOX64_DYNAREC" to "1",
            "BOX64_DYNAREC_FASTNAN" to box64DynarecFastNan.toString(),
            "BOX64_DYNAREC_SAFEFLAGS" to box64DynarecSafeFlags.toString(),
            "BOX64_DYNAREC_STRONGMEM" to box64DynarecStrongMem.toString(),
            "BOX64_LOG" to "1",
            "LD_LIBRARY_PATH" to "$nativeLibDir:$rootfsDir/usr/lib/aarch64-linux-gnu"
        )
        if (useTurnip) {
            env["VK_ICD_FILENAMES"] = "$rootfsDir/usr/share/vulkan/icd.d/freedreno_icd.aarch64.json"
            env["TU_DEBUG"] = "noconform"
        }
        return env
    }
}
