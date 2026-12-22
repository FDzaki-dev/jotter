package com.jotter.notes.updater

import android.content.Context
import android.os.Build
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Satu aset APK dalam rilis GitHub. CI (release.yml) selalu upload hasil ABI split dengan pola
 * nama `app-<abi>-release.apk` (mis. app-armeabi-v7a-release.apk, app-arm64-v8a-release.apk,
 * app-x86_64-release.apk) — lihat `files: app/build/outputs/apk/release/app-*-release.apk`.
 */
data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val size: Long
)

/** Info rilis terbaru dari GitHub Releases API (`/releases/latest`). */
data class ReleaseInfo(
    val tagName: String,
    val assets: List<ReleaseAsset>,
    val body: String
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo, val asset: ReleaseAsset) : UpdateCheckResult()
    data object UpToDate : UpdateCheckResult()
    data class NoMatchingAsset(val release: ReleaseInfo) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

/**
 * Cek rilis terbaru repo GitHub `FDzaki-dev/jotter`, lalu bandingkan nomor build di `tag_name`
 * (`build-YYYYMMDD-N`) dengan nomor build APK yang BENAR-BENAR terpasang (`versionName` `x.y.z-buildN`).
 * Keduanya dari run_number release.yml. Membuka installer lalu batal tidak dianggap terpasang.
 */
class UpdateChecker(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun checkForUpdate(): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://api.github.com/repos/$REPO/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Error("GitHub API HTTP ${response.code}")
                }
                val bodyString = response.body?.string()
                    ?: return@withContext UpdateCheckResult.Error("Respons rilis kosong")

                val json = JSONObject(bodyString)
                val tagName = json.getString("tag_name")
                val assetsJson = json.getJSONArray("assets")
                val assets = buildList {
                    for (i in 0 until assetsJson.length()) {
                        val a = assetsJson.getJSONObject(i)
                        val name = a.getString("name")
                        if (name.endsWith(".apk")) {
                            add(ReleaseAsset(name, a.getString("browser_download_url"), a.optLong("size", 0L)))
                        }
                    }
                }
                val release = ReleaseInfo(tagName, assets, json.optString("body", ""))

                val installedVersion = runCatching {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName
                }.getOrNull()
                if (isReleaseInstalled(installedVersion, tagName)) {
                    return@withContext UpdateCheckResult.UpToDate
                }

                val matchedAsset = selectAssetForDevice(assets)
                    ?: return@withContext UpdateCheckResult.NoMatchingAsset(release)

                UpdateCheckResult.UpdateAvailable(release, matchedAsset)
            }
        } catch (e: IOException) {
            UpdateCheckResult.Error(e.message ?: "Gagal terhubung ke GitHub (periksa koneksi internet)")
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Gagal memproses data rilis GitHub")
        }
    }

    /**
     * Pilih aset APK sesuai ABI device, urut prioritas [Build.SUPPORTED_ABIS] (ABI[0] = paling
     * disukai perangkat). Nama aset dari CI selalu mengandung string ABI persis.
     */
    private fun selectAssetForDevice(assets: List<ReleaseAsset>): ReleaseAsset? {
        for (abi in Build.SUPPORTED_ABIS) {
            val match = assets.firstOrNull { it.name.contains(abi) }
            if (match != null) return match
        }
        return null
    }

    companion object {
        // Publik (bukan private lagi) — dipakai ulang SettingsScreen.kt utk shortcut manual ke
        // halaman GitHub Releases, biar 1 sumber kebenaran (bukan hardcode string repo di 2 tempat).
        const val REPO = "FDzaki-dev/jotter"
    }
}

private val InstalledBuild = Regex("-build(\\d+)$")
private val ReleaseBuild = Regex("^build-\\d+-(\\d+)$")

/** True bila build terpasang sama atau lebih baru dari rilis. Format tak dikenal (mis. `-dev`) = false. */
internal fun isReleaseInstalled(versionName: String?, tagName: String): Boolean {
    val installed = InstalledBuild.find(versionName.orEmpty())?.groupValues?.get(1)?.toLongOrNull()
    val release = ReleaseBuild.find(tagName)?.groupValues?.get(1)?.toLongOrNull()
    return installed != null && release != null && installed >= release
}
