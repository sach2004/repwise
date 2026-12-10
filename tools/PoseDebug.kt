// JVM-only authoring tool: renders start / mid / end frames of every exercise motion to PNG and
// reports joint-limit and floor-contact problems. Not shipped in the app.
import com.repwise.app.animation.model.*
import com.repwise.app.content.exercise.ExerciseCatalog
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

const val FW = 260
const val FH = 280
const val SCALE = 230f

fun main(args: Array<String>) {
    val out = File(args.getOrElse(0) { "pose-out" }).apply { mkdirs() }
    val filter = args.getOrNull(1)
    var problems = 0
    val list = ExerciseCatalog.all.filter { filter == null || it.id.contains(filter) }
    for (ex in list) {
        val m = ex.motion
        val issues = mutableListOf<String>()
        m.keyframes.forEachIndexed { i, p ->
            Kinematics.limitViolations(p, m.view).forEach { issues += "kf$i $it" }
            val j = Kinematics.solve(p, m.anchorFor(), m.view)
            for (c in m.floorContacts) {
                val y = j.getValue(c).y
                val expected = if (c == Joint.ANKLE || c == Joint.ANKLE_FAR) Body.ANKLE_HEIGHT else 0.02f
                if (kotlin.math.abs(y - expected) > 0.03f) issues += "kf$i contact $c y=${"%.3f".format(y)}"
            }
        }
        if (issues.isNotEmpty()) { problems++; println("${ex.id}: ${issues.joinToString("; ")}") }
        val img = BufferedImage(FW * 3, FH, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.color = Color.WHITE; g.fillRect(0, 0, FW * 3, FH)
        listOf(0f, if (m.cyclic) 0.25f else 0.5f, if (m.cyclic) 0.5f else 1f).forEachIndexed { idx, t ->
            drawFrame(g, m, m.poseAt(t), idx * FW)
        }
        g.color = Color.BLACK; g.font = Font("SansSerif", Font.PLAIN, 12)
        g.drawString(ex.name, 6, 14)
        ImageIO.write(img, "png", File(out, "${ex.id}.png"))
    }
    println("Rendered ${list.size} exercises, $problems with issues")
}

fun drawFrame(g: java.awt.Graphics2D, m: Motion, pose: Pose, ox: Int) {
    fun px(v: Vec2) = Pair(ox + FW / 2 + v.x * SCALE, FH - 20 - v.y * SCALE)
    fun line(a: Vec2, b: Vec2, w: Float, c: Color) {
        val (x1, y1) = px(a); val (x2, y2) = px(b)
        g.color = c; g.stroke = BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(Line2D.Float(x1, y1, x2, y2))
    }
    fun circle(c: Vec2, r: Float, col: Color, fill: Boolean = true) {
        val (x, y) = px(c); val rr = r * SCALE
        g.color = col
        if (fill) g.fill(Ellipse2D.Float(x - rr, y - rr, rr * 2, rr * 2)) else {
            g.stroke = BasicStroke(2f); g.draw(Ellipse2D.Float(x - rr, y - rr, rr * 2, rr * 2))
        }
    }
    // floor
    line(Vec2(-0.6f, 0f), Vec2(0.6f, 0f), 1f, Color.LIGHT_GRAY)
    val j = Kinematics.solve(pose, m.anchorFor(), m.view)
    val equip = Color(120, 120, 120)
    for (p in m.props) when (p) {
        is Prop.Bench -> {
            line(Vec2(p.x1, p.height), Vec2(p.x2, p.height), 6f, equip)
            line(Vec2((p.x1 + p.x2) / 2, 0f), Vec2((p.x1 + p.x2) / 2, p.height), 3f, equip)
            p.backrestDeg?.let { d ->
                val dir = torsoDir(-d)
                line(Vec2(p.backX, p.height), Vec2(p.backX, p.height) + dir * p.backLength, 6f, equip)
            }
        }
        is Prop.Box -> { line(Vec2(p.x1, p.height), Vec2(p.x2, p.height), 5f, equip); line(Vec2(p.x1, 0f), Vec2(p.x1, p.height), 3f, equip); line(Vec2(p.x2, 0f), Vec2(p.x2, p.height), 3f, equip) }
        is Prop.Rail -> line(Vec2(p.x1, p.y1), Vec2(p.x2, p.y2), 2f, Color.LIGHT_GRAY)
        is Prop.FixedBar -> circle(Vec2(p.x, p.y), 0.015f, equip)
        is Prop.Cable -> { line(Vec2(p.pulleyX, p.pulleyY), j.getValue(p.at), 1.5f, equip); circle(Vec2(p.pulleyX, p.pulleyY), 0.02f, equip) }
        is Prop.Band -> line(Vec2(p.fromX, p.fromY), j.getValue(p.at), 2f, Color(200, 120, 60))
        is Prop.Link -> line(j.getValue(p.a), j.getValue(p.b), 2f, Color(200, 120, 60))
        is Prop.Crank -> circle(Vec2(p.cx, p.cy), p.r, equip, fill = false)
        else -> {}
    }
    val far = Color(185, 190, 200)
    val near = Color(40, 44, 52)
    val S = SCALE / 230f
    if (m.view == FigureView.SIDE) {
        line(j.getValue(Joint.SHOULDER), j.getValue(Joint.ELBOW_FAR), 9f * S, far)
        line(j.getValue(Joint.ELBOW_FAR), j.getValue(Joint.HAND_FAR), 8f * S, far)
        line(j.getValue(Joint.HIP), j.getValue(Joint.KNEE_FAR), 12f * S, far)
        line(j.getValue(Joint.KNEE_FAR), j.getValue(Joint.ANKLE_FAR), 10f * S, far)
        line(j.getValue(Joint.ANKLE_FAR), j.getValue(Joint.TOE_FAR), 6f * S, far)
    } else {
        line(j.getValue(Joint.HIP) + Vec2(-0.055f, 0f), j.getValue(Joint.KNEE_FAR), 12f, near)
        line(j.getValue(Joint.KNEE_FAR), j.getValue(Joint.ANKLE_FAR), 10f, near)
        line(j.getValue(Joint.NECK) + Vec2(-0.09f, -0.03f), j.getValue(Joint.ELBOW_FAR), 9f, near)
        line(j.getValue(Joint.ELBOW_FAR), j.getValue(Joint.HAND_FAR), 8f, near)
    }
    line(j.getValue(Joint.HIP), j.getValue(Joint.NECK), 16f * S, near)
    circle(j.getValue(Joint.HEAD), Body.HEAD_R, near)
    if (m.view == FigureView.SIDE) {
        line(j.getValue(Joint.HIP), j.getValue(Joint.KNEE), 12f * S, near)
        line(j.getValue(Joint.KNEE), j.getValue(Joint.ANKLE), 10f * S, near)
        line(j.getValue(Joint.ANKLE), j.getValue(Joint.TOE), 6f * S, near)
        line(j.getValue(Joint.SHOULDER), j.getValue(Joint.ELBOW), 9f * S, near)
        line(j.getValue(Joint.ELBOW), j.getValue(Joint.HAND), 8f * S, near)
    } else {
        line(j.getValue(Joint.HIP) + Vec2(0.055f, 0f), j.getValue(Joint.KNEE), 12f, near)
        line(j.getValue(Joint.KNEE), j.getValue(Joint.ANKLE), 10f, near)
        line(j.getValue(Joint.SHOULDER), j.getValue(Joint.ELBOW), 9f, near)
        line(j.getValue(Joint.ELBOW), j.getValue(Joint.HAND), 8f, near)
        line(j.getValue(Joint.NECK) + Vec2(-0.09f, -0.03f), j.getValue(Joint.SHOULDER), 10f, near)
    }
    val acc = Color(47, 91, 234)
    for (p in m.props) when (p) {
        is Prop.Barbell -> circle(j.getValue(p.at) + Vec2(p.dx, p.dy), p.plateRadius, acc, fill = false)
        is Prop.Dumbbell -> { circle(j.getValue(p.at), 0.03f, acc); if (p.alsoFar) circle(j.getValue(if (p.at == Joint.HAND) Joint.HAND_FAR else p.at), 0.03f, acc.brighter()) }
        is Prop.Kettlebell -> circle(j.getValue(p.at) + Vec2(0f, -0.04f), 0.04f, acc)
        is Prop.Pad -> circle(j.getValue(p.at) + Vec2(p.dx, p.dy), p.radius, equip)
        is Prop.Platform -> {
            val c = j.getValue(p.at); val d = limbDir(p.angleDeg) * (p.length / 2)
            line(c - d, c + d, 5f, equip)
        }
        else -> {}
    }
}
