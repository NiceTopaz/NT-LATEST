package com.nametaghelper

import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * One entry per name tag. Each finished detection is matched to the tag it belongs to, the tag's speed is
 * worked out from consecutive detections, and the box is moved to where the tag should be NOW (a detection is
 * always a little old). The box stretches in the direction of movement so a fast tag stays inside it.
 * Tested offline on real gameplay footage. Only use from one thread.
 */
class DetTracker {
    private class Track(val box: RectF, var conf: Float, var ts: Long, var arrived: Long) {
        var vx = 0f
        var vy = 0f
        var hits = 1
        var confirmed = false
    }

    private val tracks = ArrayList<Track>()

    fun clear() = tracks.clear()

    /** [dets] were found on the picture taken at time [snapTs]; it is time [now] when they arrive. */
    fun integrate(dets: List<Det>, snapTs: Long, now: Long, fw: Float, fh: Float) {
        val used = BooleanArray(tracks.size)
        val fresh = ArrayList<Track>()
        for (d in dets.sortedByDescending { it.conf }) {
            var bi = -1
            var bd = Float.MAX_VALUE
            for (i in used.indices) {
                if (used[i]) continue
                val t = tracks[i]
                val dist = hypot(t.box.centerX() - d.box.centerX(), t.box.centerY() - d.box.centerY())
                val lim = Cfg.ASSOC * max(d.box.width(), t.box.width())
                if (dist < lim && dist < bd) { bd = dist; bi = i }
            }
            if (bi >= 0) {
                used[bi] = true
                val t = tracks[bi]
                val dt = max(snapTs - t.ts, 1L).toFloat()
                val nvx = ((d.box.centerX() - t.box.centerX()) / dt).coerceIn(-Cfg.V_MAX, Cfg.V_MAX)
                val nvy = ((d.box.centerY() - t.box.centerY()) / dt).coerceIn(-Cfg.V_MAX, Cfg.V_MAX)
                t.vx = 0.5f * t.vx + 0.5f * nvx
                t.vy = 0.5f * t.vy + 0.5f * nvy
                t.box.set(d.box)
                t.conf = d.conf
                t.ts = snapTs
                t.arrived = now
                t.hits++
                if (t.hits >= Cfg.CONFIRM_HITS || d.conf >= Cfg.CONFIRM_CONF) t.confirmed = true
            } else {
                val cx = d.box.centerX() / fw
                val cy = d.box.centerY() / fh
                if (d.conf >= Cfg.needNew(cx, cy)) {
                    val t = Track(RectF(d.box), d.conf, snapTs, now)
                    t.confirmed = d.conf >= Cfg.CONFIRM_CONF
                    fresh.add(t)
                }
            }
        }
        tracks.removeAll { now - it.arrived > Cfg.HOLD_MS }
        tracks.addAll(fresh)
    }

    /** Boxes to draw at time [now], in captured-image pixels. */
    fun shown(now: Long, fw: Float, fh: Float): List<Shown> {
        val out = ArrayList<Shown>()
        for (t in tracks) {
            if (!t.confirmed || now - t.arrived > Cfg.HOLD_MS) continue
            val age = min(max(now - t.ts, 0L), Cfg.MAX_EXTRAP_MS).toFloat()
            val dx = t.vx * age
            val dy = t.vy * age
            val lag = age + Cfg.EXTRA_AGE_MS
            val padX = min(Cfg.PAD_MAX, Cfg.PAD_BASE + Cfg.STRETCH_K * abs(t.vx) * lag)
            val padY = min(Cfg.PAD_MAX, Cfg.PAD_BASE + Cfg.STRETCH_K * abs(t.vy) * lag)
            val r = RectF(
                t.box.left + dx - padX, t.box.top + dy - padY,
                t.box.right + dx + padX, t.box.bottom + dy + padY
            )
            r.left = r.left.coerceIn(0f, fw)
            r.right = r.right.coerceIn(0f, fw)
            r.top = r.top.coerceIn(0f, fh)
            r.bottom = r.bottom.coerceIn(0f, fh)
            if (r.width() > 2f && r.height() > 2f) out.add(Shown(r, t.conf))
        }
        return out
    }
}
