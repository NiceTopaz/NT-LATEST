package com.nametaghelper

/** Tuning constants. Change these if there are too many / too few boxes, or boxes lag. */
object Cfg {
    // ---- which detections are believed ----
    /** Confidence needed to START showing a new tag in a normal part of the screen. */
    const val NEW_CONF = 0.40f

    /** Same, inside game HUD areas (hotbar, bars, buttons, top bar), where wrong boxes mostly appear. */
    const val NEW_CONF_HUD = 0.65f

    /** Once a tag is shown, even a weak detection like this keeps it alive (stops flicker). */
    const val SUPPORT_CONF = 0.20f

    /** A new box is shown after this many detections in a row... */
    const val CONFIRM_HITS = 2

    /** ...or straight away if the model is this sure. */
    const val CONFIRM_CONF = 0.65f

    /** Name tags are wide and short. Boxes with a shape outside this range are ignored. */
    const val MIN_ASPECT = 1.3f
    const val MAX_ASPECT = 12.0f

    /** Smallest box (in captured-image pixels) that can be a tag. */
    const val MIN_W = 16f
    const val MIN_H = 7f

    // ---- keeping boxes on moving tags ----
    /** A box disappears this many ms after the model last saw its tag. */
    const val HOLD_MS = 250L

    /** A detection belongs to an existing box if their centres are closer than this x the box width. */
    const val ASSOC = 1.0f

    /** Fastest believable tag speed in captured pixels per millisecond. */
    const val V_MAX = 2.0f

    /** The box is moved ahead by (speed x age of the detection), but never for longer than this (ms). */
    const val MAX_EXTRAP_MS = 500L

    /** Extra padding around every box (captured pixels). */
    const val PAD_BASE = 8f

    /** The box also stretches in the direction of movement by speed x age x this. 0 = never stretch. */
    const val STRETCH_K = 1.0f

    /** Counted as extra age when stretching (ms): covers the delay between screen and drawing. */
    const val EXTRA_AGE_MS = 60f

    /** The stretch never adds more than this on each side (captured pixels). */
    const val PAD_MAX = 160f

    // ---- speed ----
    /** Long side (pixels) of the captured screen image. Smaller = faster, but far tags get harder to see. */
    const val CAPTURE_LONG_SIDE = 1024

    /** The screen is looked at (and boxes redrawn) at most this often (ms). 33 = about 30 times a second. */
    const val MIN_FRAME_MS = 33L

    /** After each detection the detector rests for (time it took) x this. 0 = run non-stop (best sync, hotter phone). */
    const val REST_FACTOR = 0.25f

    /** CPU threads for the model if the GPU is not used. */
    const val THREADS = 4

    /** Confidence needed to start a new tag at the centre (cx, cy as fractions of the screen). */
    fun needNew(cx: Float, cy: Float): Float {
        val hud =
            (cx in 0.20f..0.80f && cy > 0.74f) ||    // hotbar + health + hunger bars
            (cx < 0.26f && cy > 0.55f) ||            // FPS text + movement pad (bottom-left)
            (cx > 0.84f && cy in 0.25f..0.85f) ||    // action buttons (right side)
            (cy < 0.09f)                             // top bar (teams, menu buttons)
        return if (hud) NEW_CONF_HUD else NEW_CONF
    }
}
