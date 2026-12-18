package adrino.metro.data.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.content.res.ResourcesCompat
import adrino.metro.domain.model.IconPackInfo
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.repository.IconPackRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

private data class LoadedIconPack(
  val packageName: String,
  val resources: Resources,
  val componentDrawables: Map<String, String>,
  val packageFallbackDrawables: Map<String, String>,
  val iconBacks: List<String>,
  val iconMask: String?,
  val iconUpon: String?,
  val scaleFactor: Float,
)

class AndroidIconPackRepository(
  private val context: Context,
) : IconPackRepository {

  private val themeActions = listOf(
    "org.adw.launcher.THEMES",
    "com.novalauncher.THEME",
    "com.anddoes.launcher.THEME",
    "com.teslacoilsw.launcher.THEME",
    "com.gau.go.launcherex.theme",
    "com.fede.launcher.THEME_ICONPACK",
  )

  private var cachedPackPackage: String? = null
  private var cachedPack: LoadedIconPack? = null

  override suspend fun discoverIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val found = linkedMapOf<String, IconPackInfo>()

    for (action in themeActions) {
      val intent = Intent(action)
      val infos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
      } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, 0)
      }
      for (info in infos) {
        val pkg = info.activityInfo?.packageName ?: continue
        if (pkg == context.packageName || found.containsKey(pkg)) continue
        val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
        val icon = runCatching { info.loadIcon(pm) }.getOrNull()
        found[pkg] = IconPackInfo(packageName = pkg, label = label, icon = icon)
      }
    }

    found.values.sortedBy { it.label.lowercase() }
  }

  override suspend fun applyIconPack(
    apps: List<InstalledApp>,
    packageName: String?,
  ): List<InstalledApp> = withContext(Dispatchers.IO) {
    val pack = getLoadedIconPack(packageName) ?: return@withContext apps
    apps.map { app ->
      app.copy(
        icon = resolveIcon(
          packageName = app.packageName,
          activityName = app.activityName,
          fallbackIcon = app.icon,
          pack = pack,
        )
      )
    }
  }

  private fun getLoadedIconPack(packageName: String?): LoadedIconPack? {
    if (packageName.isNullOrBlank()) {
      cachedPackPackage = null
      cachedPack = null
      return null
    }
    if (cachedPackPackage == packageName && cachedPack != null) {
      return cachedPack
    }
    val loaded = runCatching { loadPackInternal(packageName) }.getOrNull()
    cachedPackPackage = packageName
    cachedPack = loaded
    return loaded
  }

  private fun loadPackInternal(packageName: String): LoadedIconPack? {
    val pm = context.packageManager
    val res = runCatching { pm.getResourcesForApplication(packageName) }.getOrNull() ?: return null

    val componentDrawables = hashMapOf<String, String>()
    val packageFallbacks = hashMapOf<String, String>()
    val iconBacks = mutableListOf<String>()
    var iconMask: String? = null
    var iconUpon: String? = null
    var scaleFactor = 1.0f

    fun parseParser(parser: XmlPullParser) {
      var eventType = parser.eventType
      while (eventType != XmlPullParser.END_DOCUMENT) {
        if (eventType == XmlPullParser.START_TAG) {
          when (parser.name) {
            "item" -> {
              val component = parser.getAttributeValue(null, "component")
              val drawable = parser.getAttributeValue(null, "drawable")
              if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                componentDrawables[component] = drawable
                val pkgMatch = extractPackageFromComponent(component)
                if (pkgMatch != null && !packageFallbacks.containsKey(pkgMatch)) {
                  packageFallbacks[pkgMatch] = drawable
                }
              }
            }
            "iconback" -> {
              for (i in 0 until parser.attributeCount) {
                val value = parser.getAttributeValue(i)
                if (!value.isNullOrBlank()) iconBacks += value
              }
            }
            "iconmask" -> {
              iconMask = parser.getAttributeValue(null, "img1")
                ?: parser.getAttributeValue(null, "img")
            }
            "iconupon" -> {
              iconUpon = parser.getAttributeValue(null, "img1")
                ?: parser.getAttributeValue(null, "img")
            }
            "scale" -> {
              parser.getAttributeValue(null, "factor")?.toFloatOrNull()?.let {
                scaleFactor = it.coerceIn(0.4f, 1.3f)
              }
            }
          }
        }
        eventType = parser.next()
      }
    }

    val xmlResId = res.getIdentifier("appfilter", "xml", packageName)
    if (xmlResId != 0) {
      runCatching {
        res.getXml(xmlResId).use { xmlParser -> parseParser(xmlParser) }
      }
    } else {
      runCatching {
        res.assets.open("appfilter.xml").use { stream ->
          val factory = XmlPullParserFactory.newInstance()
          val parser = factory.newPullParser()
          parser.setInput(stream, "UTF-8")
          parseParser(parser)
        }
      }
    }

    return LoadedIconPack(
      packageName = packageName,
      resources = res,
      componentDrawables = componentDrawables,
      packageFallbackDrawables = packageFallbacks,
      iconBacks = iconBacks,
      iconMask = iconMask,
      iconUpon = iconUpon,
      scaleFactor = scaleFactor,
    )
  }

  private fun resolveIcon(
    packageName: String,
    activityName: String,
    fallbackIcon: Drawable?,
    pack: LoadedIconPack,
  ): Drawable? {
    val fullComponent = "ComponentInfo{$packageName/$activityName}"
    val shortClass = if (activityName.startsWith(packageName)) {
      activityName.removePrefix(packageName)
    } else {
      activityName
    }
    val shortComponent = "ComponentInfo{$packageName/$shortClass}"

    val drawableName = pack.componentDrawables[fullComponent]
      ?: pack.componentDrawables[shortComponent]
      ?: pack.packageFallbackDrawables[packageName]

    if (!drawableName.isNullOrBlank()) {
      val loadedDrawable = loadPackDrawable(pack, drawableName)
      if (loadedDrawable != null) return loadedDrawable
    }

    if (fallbackIcon != null && (pack.iconBacks.isNotEmpty() || pack.iconMask != null || pack.iconUpon != null)) {
      val masked = runCatching { applyPackMask(pack, fallbackIcon, packageName) }.getOrNull()
      if (masked != null) return masked
    }

    return fallbackIcon
  }

  private fun loadPackDrawable(pack: LoadedIconPack, drawableName: String): Drawable? {
    val resId = pack.resources.getIdentifier(drawableName, "drawable", pack.packageName)
    if (resId == 0) return null
    return runCatching { ResourcesCompat.getDrawable(pack.resources, resId, null) }.getOrNull()
  }

  private fun applyPackMask(
    pack: LoadedIconPack,
    original: Drawable,
    seedKey: String,
  ): Drawable? {
    val size = 192
    val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)

    val origBmp = drawableToBitmap(original, size)
    val scaledSize = (size * pack.scaleFactor).toInt().coerceIn(32, size)
    val offset = (size - scaledSize) / 2

    val contentBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val contentCanvas = Canvas(contentBmp)
    val scaledOrig = Bitmap.createScaledBitmap(origBmp, scaledSize, scaledSize, true)
    contentCanvas.drawBitmap(scaledOrig, offset.toFloat(), offset.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG))

    pack.iconMask?.let { maskName ->
      loadPackDrawable(pack, maskName)?.let { maskDrawable ->
        val maskBmp = drawableToBitmap(maskDrawable, size)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
        }
        contentCanvas.drawBitmap(maskBmp, 0f, 0f, maskPaint)
      }
    }

    if (pack.iconBacks.isNotEmpty()) {
      val backIndex = (seedKey.hashCode() and 0x7fffffff) % pack.iconBacks.size
      loadPackDrawable(pack, pack.iconBacks[backIndex])?.let { backDrawable ->
        val backBmp = drawableToBitmap(backDrawable, size)
        canvas.drawBitmap(backBmp, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
      }
    }

    canvas.drawBitmap(contentBmp, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))

    pack.iconUpon?.let { uponName ->
      loadPackDrawable(pack, uponName)?.let { uponDrawable ->
        val uponBmp = drawableToBitmap(uponDrawable, size)
        canvas.drawBitmap(uponBmp, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
      }
    }

    return BitmapDrawable(context.resources, result)
  }

  private fun drawableToBitmap(drawable: Drawable, size: Int): Bitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, size, size)
    drawable.draw(canvas)
    return bmp
  }

  private fun extractPackageFromComponent(component: String): String? {
    val start = component.indexOf('{')
    val slash = component.indexOf('/')
    if (start == -1 || slash <= start + 1) return null
    return component.substring(start + 1, slash)
  }
}
