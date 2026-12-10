// JVM-only authoring tool: a Java2D port of the app's figure renderer (animation/ExerciseFigure.kt)
// for reviewing the look of every exercise without an Android device. Keep in step with the app.
import com.repwise.app.animation.model.*
import com.repwise.app.content.exercise.Exercise
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.domain.model.Muscle
import java.awt.*
import java.awt.geom.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private class Pal(val figure: Color, val shade: Color, val far: Color, val accent: Color, val eq: Color, val floor: Color, val stage: Color, val dark: Boolean)
private val DARK = Pal(Color(0xEDECE8), Color(0xB9BBC2), Color(0x3A3E46), Color(0xFF6A33), Color(0x8B8F98), Color(0x2A2D33), Color(0x14161A), true)
private val LIGHT = Pal(Color(0x1D1F24), Color(0x4A4D55), Color(0xC6C9CF), Color(0xF0561D), Color(0x8A8D94), Color(0xE3E3DF), Color(0xF7F7F5), false)

private const val CW = 300
private const val CH = 272

fun main(args: Array<String>) {
    val out = File(args.getOrElse(0) { "/tmp/figure-preview" }).apply { mkdirs() }
    val filter = args.getOrNull(1)
    val list = ExerciseCatalog.all.filter { filter == null || it.id.contains(filter) }
    for ((name, pal) in listOf("dark" to DARK, "light" to LIGHT)) {
        val cols = 4
        val rows = (list.size + cols - 1) / cols
        val img = BufferedImage(CW * cols, (CH + 18) * rows, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.color = if (pal.dark) Color(0x0E0F12) else Color(0xF2F2F0); g.fillRect(0, 0, img.width, img.height)
        list.forEachIndexed { i, e ->
            val ox = (i % cols) * CW; val oy = (i / cols) * (CH + 18)
            val t = if (e.motion.cyclic) 0.3f else 0.72f
            val sub = g.create(ox + 3, oy + 3, CW - 6, CH - 6) as Graphics2D
            render(sub, e, t, pal, CW - 6, CH - 6)
            sub.dispose()
            g.color = if (pal.dark) Color(0xA3A5AC) else Color(0x5C5F66); g.font = Font("SansSerif", Font.PLAIN, 12)
            g.drawString(e.name, ox + 6, oy + CH + 12)
        }
        ImageIO.write(img, "png", File(out, "figures_$name.png"))
    }
    println("rendered ${list.size}")
}

private class Mp(val s: Float, val ox: Float, val oy: Float) {
    fun p(v: Vec2) = Point2D.Float(ox + v.x * s, oy - v.y * s)
    fun len(w: Float) = w * s
}

private fun alpha(c: Color, a: Float) = Color(c.red, c.green, c.blue, (a.coerceIn(0f, 1f) * 255).toInt())
private fun lerpC(a: Color, b: Color, t: Float) = Color(
    (a.red + (b.red - a.red) * t).toInt(), (a.green + (b.green - a.green) * t).toInt(), (a.blue + (b.blue - a.blue) * t).toInt(),
    (a.alpha + (b.alpha - a.alpha) * t).toInt(),
)

private fun bounds(m: Motion): Pair<Vec2, Vec2> {
    var minX = Float.MAX_VALUE; var minY = 0f; var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
    fun add(v: Vec2, r: Float = 0f) { minX = min(minX, v.x - r); maxX = max(maxX, v.x + r); minY = min(minY, v.y - r); maxY = max(maxY, v.y + r) }
    for (i in 0..16) Kinematics.solve(m.poseAt(i / 16f), m.anchorFor(), m.view).forEach { (j, v) -> add(v, if (j == Joint.HEAD) Body.HEAD_R + 0.012f else 0.045f) }
    m.props.forEach { p ->
        when (p) {
            is Prop.Bench -> { add(Vec2(p.x1, p.height)); add(Vec2(p.x2, p.height)); p.backrestDeg?.let { add(Vec2(p.backX, p.height) + torsoDir(-it) * p.backLength) } }
            is Prop.Box -> { add(Vec2(p.x1, p.height)); add(Vec2(p.x2, 0f)) }
            is Prop.Rail -> { add(Vec2(p.x1, p.y1)); add(Vec2(p.x2, p.y2)) }
            is Prop.Cable -> add(Vec2(p.pulleyX, p.pulleyY), 0.03f)
            is Prop.Band -> add(Vec2(p.fromX, p.fromY), 0.02f)
            is Prop.FixedBar -> add(Vec2(p.x, p.y), 0.03f)
            is Prop.Crank -> add(Vec2(p.cx, p.cy), p.r + 0.02f)
            else -> {}
        }
    }
    minX -= 0.1f; maxX += 0.1f
    return Vec2(minX, minY - 0.03f) to Vec2(maxX, maxY + 0.02f)
}

private fun Graphics2D.capsule(a: Point2D.Float, b: Point2D.Float, ra: Float, rb: Float, paint: Paint) {
    val dx = b.x - a.x; val dy = b.y - a.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
    val nx = -dy / len; val ny = dx / len
    val path = Path2D.Float().apply {
        moveTo(a.x + nx * ra, a.y + ny * ra); lineTo(b.x + nx * rb, b.y + ny * rb)
        lineTo(b.x - nx * rb, b.y - ny * rb); lineTo(a.x - nx * ra, a.y - ny * ra); closePath()
    }
    val area = Area(path)
    area.add(Area(Ellipse2D.Float(a.x - ra, a.y - ra, ra * 2, ra * 2)))
    area.add(Area(Ellipse2D.Float(b.x - rb, b.y - rb, rb * 2, rb * 2)))
    this.paint = paint; fill(area)
}

private fun shading(a: Point2D.Float, b: Point2D.Float, r: Float, lit: Color, shade: Color): Paint {
    val dx = b.x - a.x; val dy = b.y - a.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
    val nx = -dy / len; val ny = dx / len
    val mx = (a.x + b.x) / 2; val my = (a.y + b.y) / 2
    return LinearGradientPaint(Point2D.Float(mx - nx * r, my - ny * r), Point2D.Float(mx + nx * r + 0.01f, my + ny * r + 0.01f), floatArrayOf(0f, 0.5f, 1f), arrayOf(lit, lit, shade))
}

private fun render(g: Graphics2D, e: Exercise, t: Float, pal: Pal, w: Int, h: Int) {
    val motion = e.motion
    val muscles = e.primary.toSet()
    val b = bounds(motion)
    val pad = 0.1f
    val bw = b.second.x - b.first.x; val bh = b.second.y - b.first.y
    val s = min(w / (bw * (1 + 2 * pad)), h / (bh * (1 + 2 * pad)))
    val cx = (b.first.x + b.second.x) / 2; val cy = (b.first.y + b.second.y) / 2
    val m = Mp(s, w / 2 - cx * s, h / 2 + cy * s)
    // stage
    g.color = pal.stage; g.fill(RoundRectangle2D.Float(0f, 0f, w.toFloat(), h.toFloat(), 40f, 40f))
    g.paint = RadialGradientPaint(Point2D.Float(w / 2f, h * 0.42f), max(w, h) * 0.6f, floatArrayOf(0f, 1f),
        arrayOf(if (pal.dark) Color(255, 255, 255, 15) else Color(255, 255, 255, 230), Color(255, 255, 255, 0)))
    g.fill(RoundRectangle2D.Float(0f, 0f, w.toFloat(), h.toFloat(), 40f, 40f))
    g.paint = LinearGradientPaint(0f, 0f, w.toFloat(), 0f, floatArrayOf(0f, 0.3f, 0.7f, 1f), arrayOf(alpha(pal.floor, 0f), pal.floor, pal.floor, alpha(pal.floor, 0f)))
    g.fill(Rectangle2D.Float(0f, m.oy - 1f, w.toFloat(), 2f))

    val pose = motion.poseAt(t)
    val j = Kinematics.solve(pose, motion.anchorFor(), motion.view)
    fun J(x: Joint) = j.getValue(x)
    fun P(x: Joint) = m.p(J(x))
    val effort = t

    // shadow
    val lowest = j.values.minOf { it.y }
    val sa = (if (pal.dark) 0.55f else 0.16f) * (1f - (lowest / 0.5f).coerceIn(0f, 0.8f))
    val sc = m.p(Vec2(J(Joint.HIP).x, 0f))
    g.paint = RadialGradientPaint(sc, m.len(0.28f), floatArrayOf(0f, 1f), arrayOf(Color(0f, 0f, 0f, sa), Color(0f, 0f, 0f, 0f)))
    g.fill(Ellipse2D.Float(sc.x - m.len(0.3f), sc.y - m.len(0.035f), m.len(0.6f), m.len(0.07f)))

    fun line(a: Point2D.Float, bb: Point2D.Float, wd: Float, c: Color) { g.color = c; g.stroke = BasicStroke(wd, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(Line2D.Float(a, bb)) }
    fun circ(c: Point2D.Float, r: Float, col: Color, stroke: Float? = null) {
        g.color = col
        if (stroke == null) g.fill(Ellipse2D.Float(c.x - r, c.y - r, 2 * r, 2 * r))
        else { g.stroke = BasicStroke(stroke); g.draw(Ellipse2D.Float(c.x - r, c.y - r, 2 * r, 2 * r)) }
    }
    val eq = pal.eq; val eqSoft = alpha(pal.eq, 0.35f)
    motion.props.forEach { p ->
        when (p) {
            is Prop.Bench -> {
                val padW = m.len(0.036f)
                line(m.p(Vec2(p.x1, p.height)), m.p(Vec2(p.x2, p.height)), padW, eq)
                val l1 = p.x1 + (p.x2 - p.x1) * 0.18f; val l2 = p.x2 - (p.x2 - p.x1) * 0.18f
                line(m.p(Vec2(l1, 0f)), m.p(Vec2(l1, p.height)), m.len(0.014f), eqSoft)
                line(m.p(Vec2(l2, 0f)), m.p(Vec2(l2, p.height)), m.len(0.014f), eqSoft)
                p.backrestDeg?.let { d -> line(m.p(Vec2(p.backX, p.height)), m.p(Vec2(p.backX, p.height) + torsoDir(-d) * p.backLength), padW, eq) }
            }
            is Prop.Box -> { val tl = m.p(Vec2(p.x1, p.height)); g.color = eqSoft; g.fill(RoundRectangle2D.Float(tl.x, tl.y, m.len(p.x2 - p.x1), m.len(p.height), 6f, 6f)); line(tl, m.p(Vec2(p.x2, p.height)), m.len(0.016f), eq) }
            is Prop.Rail -> line(m.p(Vec2(p.x1, p.y1)), m.p(Vec2(p.x2, p.y2)), m.len(0.01f), alpha(eq, 0.45f))
            is Prop.FixedBar -> circ(m.p(Vec2(p.x, p.y)), m.len(0.016f), eq)
            is Prop.Cable -> { line(m.p(Vec2(p.pulleyX, p.pulleyY)), P(p.at), m.len(0.006f), alpha(eq, 0.7f)); circ(m.p(Vec2(p.pulleyX, p.pulleyY)), m.len(0.024f), eq); circ(m.p(Vec2(p.pulleyX, p.pulleyY)), m.len(0.01f), pal.stage) }
            is Prop.Band -> line(m.p(Vec2(p.fromX, p.fromY)), P(p.at), m.len(0.01f), alpha(pal.accent, 0.6f))
            is Prop.Link -> line(P(p.a), P(p.b), m.len(0.01f), alpha(pal.accent, 0.6f))
            is Prop.Crank -> circ(m.p(Vec2(p.cx, p.cy)), m.len(p.r), alpha(eq, 0.6f), m.len(0.008f))
            else -> {}
        }
    }
    // guide + trail
    if (!motion.isometric) {
        val guide = (0..32).map { m.p(Kinematics.solve(motion.poseAt(it / 32f), motion.anchorFor(), motion.view).getValue(motion.trace)) }
        g.color = alpha(pal.accent, 0.22f)
        g.stroke = BasicStroke(m.len(0.005f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, floatArrayOf(2f, m.len(0.018f)), 0f)
        val path = Path2D.Float().apply { moveTo(guide[0].x, guide[0].y); guide.drop(1).forEach { lineTo(it.x, it.y) } }
        g.draw(path)
        val trail = (0..14).mapNotNull { k ->
            val q = t - k * 0.022f
            val qq = if (motion.cyclic) ((q % 1f) + 1f) % 1f else q
            if (!motion.cyclic && qq < 0f) null else m.p(Kinematics.solve(motion.poseAt(qq), motion.anchorFor(), motion.view).getValue(motion.trace))
        }
        trail.forEachIndexed { k, v -> val f = 1f - k / trail.size.toFloat(); circ(v, m.len(0.004f + 0.011f * f), alpha(pal.accent, 0.55f * f * f)) }
    }

    val wTH = 0.064f; val wTC = 0.08f; val wThigh = 0.056f; val wKnee = 0.042f; val wAnkle = 0.03f; val wSh = 0.042f; val wEl = 0.034f; val wWr = 0.026f
    val heat = 0.55f + 0.45f * effort
    val ember = lerpC(alpha(pal.accent, 0.75f), pal.accent, heat)

    fun belly(a: Joint, bJ: Joint, ra: Float, rb: Float, front: Boolean, anteriorCcw: Boolean) {
        val A = J(a); val B = J(bJ); val d = B - A; val len = d.length().coerceAtLeast(1e-4f); val u = d * (1f / len)
        val ccw = Vec2(-u.y, u.x); val ant = if (anteriorCcw) ccw else ccw * -1f
        val side = if (front) ant else ant * -1f
        val o1 = side * (ra * 0.42f); val o2 = side * (rb * 0.42f)
        val s1 = A + d * 0.16f + o1; val mid = A + d * 0.42f + (o1 + o2) * 0.6f; val s2 = A + d * 0.84f + o2
        val r1 = m.len(ra * 0.5f); val rM = m.len((ra + rb) * 0.36f); val r2 = m.len(rb * 0.36f)
        val haloA = (if (pal.dark) 0.10f else 0.07f) + 0.12f * effort
        listOf(1.9f to haloA * 0.45f, 1.4f to haloA).forEach { (k, al) ->
            val halo = alpha(pal.accent, al)
            g.capsule(m.p(s1), m.p(mid), r1 * k, rM * k, halo); g.capsule(m.p(mid), m.p(s2), rM * k, r2 * k, halo)
        }
        val p1 = m.p(s1); val p2 = m.p(s2)
        val paint = GradientPaint(p1, ember, Point2D.Float(p2.x + 0.01f, p2.y + 0.01f), lerpC(ember, Color.WHITE, if (pal.dark) 0.22f * effort else 0.12f * effort))
        g.capsule(m.p(s1), m.p(mid), r1, rM, paint); g.capsule(m.p(mid), m.p(s2), rM, r2, paint)
    }
    fun overlay(a: Joint, bJ: Joint, ra: Float, rb: Float, front: Boolean, back: Boolean, ccw: Boolean) {
        if (front) belly(a, bJ, ra, rb, true, ccw); if (back) belly(a, bJ, ra, rb, false, ccw)
    }
    fun any(vararg mm: Muscle) = mm.any { it in muscles }
    fun limb(a: Joint, bJ: Joint, ra: Float, rb: Float, near: Boolean) {
        val pa = P(a); val pb = P(bJ)
        g.capsule(pa, pb, m.len(ra), m.len(rb), if (near) shading(pa, pb, m.len(max(ra, rb)), pal.figure, pal.shade) else pal.far)
    }
    fun foot(a: Joint, bJ: Joint, near: Boolean) = g.capsule(P(a), P(bJ), m.len(0.024f), m.len(0.014f), if (near) pal.figure else pal.far)
    fun head() {
        val c = P(Joint.HEAD); val r = m.len(Body.HEAD_R)
        g.capsule(P(Joint.NECK), c, m.len(0.024f), m.len(0.022f), pal.shade)
        g.paint = RadialGradientPaint(Point2D.Float(c.x - r * 0.3f, c.y - r * 0.35f), r * 1.5f, floatArrayOf(0f, 0.5f, 1f), arrayOf(pal.figure, pal.figure, pal.shade))
        g.fill(Ellipse2D.Float(c.x - r, c.y - r, 2 * r, 2 * r))
    }
    if (motion.view == FigureView.SIDE) {
        limb(Joint.HIP, Joint.KNEE_FAR, wThigh, wKnee, false); limb(Joint.KNEE_FAR, Joint.ANKLE_FAR, wKnee, wAnkle, false); foot(Joint.ANKLE_FAR, Joint.TOE_FAR, false)
        limb(Joint.SHOULDER, Joint.ELBOW_FAR, wSh, wEl, false); limb(Joint.ELBOW_FAR, Joint.HAND_FAR, wEl, wWr, false)
        val hip = P(Joint.HIP); val neck = P(Joint.NECK)
        g.capsule(hip, neck, m.len(wTH), m.len(wTC * 0.82f), shading(hip, neck, m.len(wTC), pal.figure, pal.shade))
        overlay(Joint.HIP, Joint.NECK, wTH, wTC * 0.95f, any(Muscle.CHEST, Muscle.ABS, Muscle.OBLIQUES), any(Muscle.LATS, Muscle.UPPER_BACK, Muscle.TRAPS, Muscle.LOWER_BACK), false)
        if (Muscle.GLUTES in muscles) {
            val n = J(Joint.NECK) - J(Joint.HIP); val ln = n.length(); val back = Vec2(-n.y / ln, n.x / ln)
            val gc = m.p(J(Joint.HIP) + back * 0.022f + n * (0.04f / ln))
            circ(gc, m.len(0.062f), alpha(pal.accent, 0.06f + 0.08f * effort)); circ(gc, m.len(0.046f), alpha(pal.accent, 0.1f + 0.12f * effort)); circ(gc, m.len(0.032f), ember)
        }
        head()
        limb(Joint.HIP, Joint.KNEE, wThigh, wKnee, true); overlay(Joint.HIP, Joint.KNEE, wThigh, wKnee, any(Muscle.QUADS, Muscle.ADDUCTORS), any(Muscle.HAMSTRINGS, Muscle.GLUTES), true)
        limb(Joint.KNEE, Joint.ANKLE, wKnee, wAnkle, true); overlay(Joint.KNEE, Joint.ANKLE, wKnee, wAnkle, false, any(Muscle.CALVES), true)
        foot(Joint.ANKLE, Joint.TOE, true)
        limb(Joint.SHOULDER, Joint.ELBOW, wSh, wEl, true); overlay(Joint.SHOULDER, Joint.ELBOW, wSh, wEl, any(Muscle.BICEPS, Muscle.FRONT_DELTS), any(Muscle.TRICEPS, Muscle.REAR_DELTS), true)
        if (any(Muscle.SIDE_DELTS, Muscle.FRONT_DELTS, Muscle.REAR_DELTS)) { circ(P(Joint.SHOULDER), m.len(0.058f), alpha(pal.accent, 0.06f + 0.08f * effort)); circ(P(Joint.SHOULDER), m.len(0.043f), alpha(pal.accent, 0.1f + 0.12f * effort)); circ(P(Joint.SHOULDER), m.len(0.03f), ember) }
        limb(Joint.ELBOW, Joint.HAND, wEl, wWr, true); overlay(Joint.ELBOW, Joint.HAND, wEl, wWr, any(Muscle.FOREARMS), false, true)
    } else {
        val hipC = J(Joint.HIP); val hipL = m.p(hipC + Vec2(-0.055f, 0f)); val hipR = m.p(hipC + Vec2(0.055f, 0f))
        val neckV = J(Joint.NECK); val shL = m.p(neckV + Vec2(-0.09f, -Body.SHOULDER_DROP)); val shR = P(Joint.SHOULDER)
        fun seg(a: Point2D.Float, bb: Point2D.Float, ra: Float, rb: Float) = g.capsule(a, bb, m.len(ra), m.len(rb), shading(a, bb, m.len(max(ra, rb)), pal.figure, pal.shade))
        seg(hipL, P(Joint.KNEE_FAR), wThigh, wKnee); seg(P(Joint.KNEE_FAR), P(Joint.ANKLE_FAR), wKnee, wAnkle)
        seg(hipR, P(Joint.KNEE), wThigh, wKnee); seg(P(Joint.KNEE), P(Joint.ANKLE), wKnee, wAnkle)
        val torso = Path2D.Float().apply { moveTo(hipL.x - m.len(0.03f), hipL.y); lineTo(hipR.x + m.len(0.03f), hipR.y); lineTo(shR.x + m.len(0.02f), shR.y); lineTo(shL.x - m.len(0.02f), shL.y); closePath() }
        g.paint = GradientPaint(0f, shL.y, pal.figure, 0f, hipL.y + 0.01f, pal.shade); g.fill(torso)
        circ(shL, m.len(0.04f), pal.figure); circ(shR, m.len(0.04f), pal.figure)
        seg(shL, P(Joint.ELBOW_FAR), wSh, wEl); seg(P(Joint.ELBOW_FAR), P(Joint.HAND_FAR), wEl, wWr)
        seg(shR, P(Joint.ELBOW), wSh, wEl); seg(P(Joint.ELBOW), P(Joint.HAND), wEl, wWr)
        if (any(Muscle.SIDE_DELTS, Muscle.REAR_DELTS, Muscle.FRONT_DELTS, Muscle.BICEPS, Muscle.TRICEPS)) listOf(shL, shR).forEach { circ(it, m.len(0.062f), alpha(pal.accent, 0.06f + 0.08f * effort)); circ(it, m.len(0.047f), alpha(pal.accent, 0.1f + 0.12f * effort)); circ(it, m.len(0.034f), ember) }
        if (any(Muscle.CHEST, Muscle.UPPER_BACK)) { val y = neckV + Vec2(0f, -0.075f); g.capsule(m.p(y + Vec2(-0.055f, 0f)), m.p(y + Vec2(0.055f, 0f)), m.len(0.026f), m.len(0.026f), ember) }
        if (any(Muscle.QUADS, Muscle.ADDUCTORS)) listOf(hipL to P(Joint.KNEE_FAR), hipR to P(Joint.KNEE)).forEach { (a, bb) ->
            val mid = Point2D.Float(a.x + (bb.x - a.x) * 0.45f, a.y + (bb.y - a.y) * 0.45f)
            g.capsule(Point2D.Float(a.x + (bb.x - a.x) * 0.15f, a.y + (bb.y - a.y) * 0.15f), mid, m.len(0.024f), m.len(0.03f), ember)
        }
        head()
    }
    motion.props.forEach { p ->
        when (p) {
            is Prop.Barbell -> { val c = m.p(J(p.at) + Vec2(p.dx, p.dy)); val r = m.len(p.plateRadius); circ(c, r, alpha(eq, 0.22f)); circ(c, r, eq, m.len(0.012f)); circ(c, r * 0.62f, eq, m.len(0.005f)); circ(c, m.len(0.016f), eq) }
            is Prop.Dumbbell -> {
                fun db(c: Point2D.Float, col: Color) { val r = m.len(0.032f); circ(c, r, col); circ(c, r * 0.6f, alpha(pal.stage, 0.35f), r * 0.18f); circ(c, r * 0.18f, alpha(pal.stage, 0.5f)) }
                if (motion.view == FigureView.SIDE && p.alsoFar && p.at == Joint.HAND) db(P(Joint.HAND_FAR), pal.far)
                db(P(p.at), eq)
                if (motion.view == FigureView.FRONT && p.alsoFar) db(P(Joint.HAND_FAR), eq)
            }
            is Prop.Kettlebell -> { circ(m.p(J(p.at) + Vec2(0f, -0.05f)), m.len(0.042f), eq); circ(P(p.at), m.len(0.022f), eq, m.len(0.009f)) }
            is Prop.Pad -> circ(m.p(J(p.at) + Vec2(p.dx, p.dy)), m.len(p.radius), eq)
            is Prop.Platform -> { val c = J(p.at); val d = limbDir(p.angleDeg) * (p.length / 2); line(m.p(c - d), m.p(c + d), m.len(0.024f), eq) }
            else -> {}
        }
    }
}
