package moe.chenxy.oppopods.hook

import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.LinearLayout

internal object MiCardShape {
    // Resolve by name: MiLink renumbers resources between releases.
    fun apply(root: View, game: View) {
        runCatching<Unit> {
            val res = game.resources
            val pkg = res.getResourcePackageName(game.id)
            fun View.named(name: String): View? {
                val key = res.getIdentifier(name, "id", pkg)
                return if (key == 0) null else findViewById<View>(key)
            }

            val slotName = when (res.getResourceEntryName(game.id)) {
                "mi_audio_ringing_view" -> "mi_audio_ring_card"
                "audio_effect_view" -> "audio_effect_card"
                else -> return
            }
            val slot = game.parent as? LinearLayout ?: return
            val column = slot.parent as? LinearLayout ?: return
            if (column.orientation != LinearLayout.VERTICAL || root.named(slotName) !== slot) return
            val anc = column.named("anc_select_card") ?: return
            val more = column.named("headset_more_settings") ?: return
            if (anc.parent !== column || more.parent !== column) return

            // circulate_card_device_synergy: the visible surface has its own 16dp insets.
            val card = game.named("item_cardview") ?: return
            val content = card.named("item_container") ?: return
            if (content.parent !== card) return
            val path = mutableListOf(content, card)
            while (path.last() !== game) {
                path.add(path.last().parent as? View ?: return)
            }
            val rows = path + listOf(slot, anc)
            if (rows.any { it.layoutParams !is ViewGroup.MarginLayoutParams }) return
            val radiusId = res.getIdentifier("circulate_headset_detail_card_corner_radius", "dimen", pkg)
            if (radiusId == 0) return
            val radius = minOf(res.getDimension(radiusId), listOf(anc, more, game, card).map { it.height }.filter { it > 0 }.minOrNull()?.div(2f) ?: res.getDimension(radiusId))
            if (radius <= 0f) return

            rows.forEach { fillWidth(it) }
            listOf(anc, game, card, content).forEach { round(it, radius) }
        }.onFailure { android.util.Log.w("OppoPods-MiLink", "Card styling failed", it) }
    }

    private fun fillWidth(view: View) {
        val lp = view.layoutParams as ViewGroup.MarginLayoutParams
        if (lp.width == ViewGroup.LayoutParams.MATCH_PARENT && lp.leftMargin == 0 &&
            lp.rightMargin == 0 && lp.marginStart == 0 && lp.marginEnd == 0) return
        lp.width = ViewGroup.LayoutParams.MATCH_PARENT
        lp.leftMargin = 0
        lp.rightMargin = 0
        lp.marginStart = 0
        lp.marginEnd = 0
        view.layoutParams = lp
    }

    private fun round(view: View, radius: Float) {
        val bg = view.background
        if (bg is GradientDrawable && bg.cornerRadius != radius) {
            (bg.mutate() as GradientDrawable).cornerRadius = radius
        }
        if ((view.outlineProvider as? Rounded)?.radius != radius) {
            view.outlineProvider = Rounded(radius)
        }
        if (!view.clipToOutline) view.clipToOutline = true
    }

    private class Rounded(val radius: Float) : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            val w = view.width
            val h = view.height
            outline.setRoundRect(0, 0, w, h, minOf(radius, w / 2f, h / 2f))
        }
    }
}
