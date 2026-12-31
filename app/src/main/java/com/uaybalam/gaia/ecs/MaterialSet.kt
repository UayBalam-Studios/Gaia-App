package com.uaybalam.gaia.ecs

import android.graphics.Bitmap
import androidx.core.graphics.toColorInt
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.uaybalam.gaia.config.LightMode
import com.uaybalam.gaia.config.PlatformConfig
import com.uaybalam.gaia.config.VisualConfig
import com.uaybalam.gaia.core.catalog.CatalogItem
import com.uaybalam.gaia.core.config.OverlayConfig
import com.uaybalam.gaia.core.config.ShadowConfig
import com.uaybalam.gaia.core.plan.PinKind

class MaterialSet {
    private val owned = ArrayList<Material>()

    val grid: Material by lazy { own(unlit(Color4(1f, 1f, 1f, VisualConfig.GRID_ALPHA), transparent = true)) }

    val selectionRing: Material by lazy { own(unlit(color(VisualConfig.SELECTION_3D), transparent = true)) }

    val outline: Material by lazy { own(unlit(color(VisualConfig.WHITE_3D), transparent = true)) }

    val fadedOutline: Material by lazy {
        own(unlit(color(VisualConfig.WHITE_3D, OverlayConfig.FADE_OUTLINE_OPACITY), transparent = true))
    }

    val marker: Material by lazy { own(unlit(color(VisualConfig.MARKER_3D))) }

    val contactShadow: UnlitMaterial by lazy {
        own(unlit(color(VisualConfig.BLACK_3D, ShadowConfig.CONTACT_ALPHA), transparent = true))
    }

    fun setContactAlpha(alpha: Float) = contactShadow.setBaseColor(color(VisualConfig.BLACK_3D, alpha))

    val sunShadow: Material by lazy { own(unlit(color(VisualConfig.BLACK_3D, ShadowConfig.ALPHA), transparent = true)) }

    val boundary: Material by lazy { own(unlit(color(VisualConfig.SELECTION_3D, VisualConfig.BOUNDARY_ALPHA), transparent = true)) }

    val walkLine: Material by lazy { own(unlit(color(VisualConfig.SELECTION_3D))) }

    val pole: Material by lazy { own(unlit(color(VisualConfig.WHITE_3D))) }

    val plusPlate: Material by lazy { own(unlit(color(VisualConfig.SELECTION_3D))) }

    val measure: Material by lazy { own(unlit(color(VisualConfig.MEASURE_3D))) }

    val clearance: Material by lazy { own(unlit(color(VisualConfig.WHITE_3D))) }

    val outsideOutline: Material by lazy { own(unlit(color(VisualConfig.INVALID_3D))) }

    val warningOutline: Material by lazy { own(unlit(color(VisualConfig.WARNING_3D))) }

    private val pins = HashMap<PinKind, Material>()

    fun pin(kind: PinKind): Material = pins.getOrPut(kind) { own(unlit(color(VisualConfig.pin3d(kind)))) }

    private val items = HashMap<Pair<String, Boolean>, Material>()

    fun item(type: CatalogItem, mode: LightMode): Material =
        items.getOrPut(type.id to (mode == LightMode.UNLIT_BAKED)) {
            val swatch = color(type.swatch.toColorInt())
            own(
                if (mode == LightMode.UNLIT_BAKED) {
                    unlit(swatch)
                } else {
                    PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
                        setBaseColor(swatch)
                        setRoughness(VisualConfig.ITEM_ROUGHNESS)
                        setMetallic(0f)
                    }
                },
            )
        }

    private val solids = HashMap<Pair<Int, Boolean>, Material>()

    fun solid(argb: Int, mode: LightMode): Material =
        solids.getOrPut(argb to (mode == LightMode.UNLIT_BAKED)) {
            own(
                if (mode == LightMode.UNLIT_BAKED) {
                    unlit(color(argb))
                } else {
                    PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
                        setBaseColor(color(argb))
                        setRoughness(VisualConfig.ITEM_ROUGHNESS)
                        setMetallic(0f)
                    }
                },
            )
        }

    private val tints = HashMap<Pair<Int, Float>, Material>()

    fun tint(argb: Int, alpha: Float): Material = tints.getOrPut(argb to alpha) { own(unlit(color(argb, alpha), transparent = true)) }

    private val palettes = HashMap<Boolean, Material>()
    private val glasses = HashMap<Boolean, Material>()
    private val textures = ArrayList<TextureResource>()

    fun palette(mode: LightMode): Material? = palettes[mode == LightMode.UNLIT_BAKED]

    fun setPalette(mode: LightMode, texture: TextureResource) {
        texture.toGlobal()
        textures += texture
        palettes[mode == LightMode.UNLIT_BAKED] =
            own(
                if (mode == LightMode.UNLIT_BAKED) {
                    UnlitMaterial.create(BlendingMode.OPAQUE).apply { setBaseColorTexture(texture) }
                } else {
                    PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
                        setBaseColorTexture(texture)
                        setRoughness(VisualConfig.MODEL_ROUGHNESS)
                        setMetallic(0f)
                    }
                },
            )
    }

    private class ModelTexture(val texture: TextureResource, val bitmap: Bitmap?)

    private data class TexturedKey(val name: String, val unlit: Boolean, val transparent: Boolean)

    private val modelTextures = HashMap<String, ModelTexture>()
    private val textured = HashMap<TexturedKey, Material>()

    fun hasModelTexture(name: String): Boolean = name in modelTextures

    fun setModelTexture(name: String, texture: TextureResource, bitmap: Bitmap) {
        if (name in modelTextures) return
        texture.toGlobal()
        val kept = if (PlatformConfig.KEEP_TEXTURE_BITMAPS) bitmap else null
        if (kept == null) bitmap.recycle()
        modelTextures[name] = ModelTexture(texture, kept)
    }

    fun textured(name: String, mode: LightMode, transparent: Boolean, roughness: Double?, metallic: Double?): Material? {
        val texture = modelTextures[name]?.texture ?: return null
        return textured.getOrPut(TexturedKey(name, mode == LightMode.UNLIT_BAKED, transparent)) {
            val blending = if (transparent) BlendingMode.TRANSPARENT else BlendingMode.OPAQUE
            own(
                if (mode == LightMode.UNLIT_BAKED) {
                    UnlitMaterial.create(blending).apply { setBaseColorTexture(texture) }
                } else {
                    PhysicallyBasedMaterial.create(blending).apply {
                        setBaseColorTexture(texture)
                        setRoughness(roughness?.toFloat() ?: VisualConfig.MODEL_ROUGHNESS)
                        setMetallic(metallic?.toFloat() ?: 0f)
                        if (transparent) setOpacity(1f)
                    }
                },
            )
        }
    }

    fun glass(mode: LightMode): Material =
        glasses.getOrPut(mode == LightMode.UNLIT_BAKED) {
            own(
                if (mode == LightMode.UNLIT_BAKED) {
                    unlit(color(VisualConfig.GLASS_3D, VisualConfig.GLASS_ALPHA), transparent = true)
                } else {
                    PhysicallyBasedMaterial.create(BlendingMode.TRANSPARENT).apply {
                        setBaseColor(color(VisualConfig.GLASS_3D))
                        setOpacity(VisualConfig.GLASS_ALPHA)
                        setMetallic(0f)
                    }
                },
            )
        }

    private fun <T : Material> own(material: T): T {
        material.toGlobal()
        owned += material
        return material
    }

    fun dispose() {
        owned.forEach { it.close() }
        owned.clear()
        textured.clear()
        textures.forEach { it.close() }
        textures.clear()
        modelTextures.values.forEach {
            it.texture.close()
            it.bitmap?.recycle()
        }
        modelTextures.clear()
    }

    companion object {
        fun unlit(color: Color4, transparent: Boolean = false): UnlitMaterial =
            UnlitMaterial.create(if (transparent) BlendingMode.TRANSPARENT else BlendingMode.OPAQUE).apply {
                setBaseColor(color)
            }

        fun color(argb: Int, alpha: Float = (argb ushr 24 and 0xFF) / 255f): Color4 =
            Color4((argb shr 16 and 0xFF) / 255f, (argb shr 8 and 0xFF) / 255f, (argb and 0xFF) / 255f, alpha)
    }
}
