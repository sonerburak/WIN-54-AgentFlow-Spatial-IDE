package com.agentflow.spatialide.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import com.agentflow.spatialide.core.AgentNode
import com.agentflow.spatialide.core.AgentNodeGraph
import com.agentflow.spatialide.core.ExecutionState
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class SpatialSwarmView(
    context: Context,
    private val graph: AgentNodeGraph
) : View(context) {

    var selectedNodeId: String = "orch-01"
    var autoOrbit: Boolean = true
    var onNodeSelected: ((AgentNode) -> Unit)? = null

    private var yaw: Float = 0.45f
    private var pitch: Float = 0.24f
    private var phase: Float = 0f

    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var isDragging = false

    private data class ProjectedNode(
        val node: AgentNode,
        val sx: Float,
        val sy: Float,
        val depth: Float,
        val scale: Float
    )

    private val projectedMap = HashMap<String, ProjectedNode>()

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#070B14")
        style = Paint.Style.FILL
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(38, 99, 102, 241)
        strokeWidth = 1.5f
    }
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(110, 129, 140, 248)
        strokeWidth = 2.4f
    }
    private val edgeActivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(200, 245, 196, 81)
        strokeWidth = 3.2f
    }
    private val packetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#111A2E")
        style = Paint.Style.FILL
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.2f
    }
    private val selectRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F5C451")
        style = Paint.Style.STROKE
        strokeWidth = 4.2f
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F8FAFC")
        textAlign = Paint.Align.CENTER
        textSize = 24f
        isFakeBoldText = true
    }
    private val subLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textAlign = Paint.Align.CENTER
        textSize = 17f
    }

    private fun project(x: Float, y: Float, z: Float, cx: Float, cy: Float, fov: Float): Triple<Float, Float, Float> {
        val cosY = cos(yaw)
        val sinY = sin(yaw)
        val rx = x * cosY - z * sinY
        val rz = x * sinY + z * cosY

        val cosP = cos(pitch)
        val sinP = sin(pitch)
        val ry = y * cosP - rz * sinP
        val fz = y * sinP + rz * cosP

        val camDist = 4.2f
        val depth = max(0.8f, camDist + fz)
        val scale = fov / depth
        val sx = cx + rx * scale
        val sy = cy - ry * scale
        return Triple(sx, sy, depth)
    }

    private fun stateColor(state: ExecutionState): Int = when (state) {
        ExecutionState.RUNNING -> Color.parseColor("#F5C451")
        ExecutionState.VERIFIED -> Color.parseColor("#10B981")
        ExecutionState.BLOCKED -> Color.parseColor("#F59E0B")
        ExecutionState.FAILED -> Color.parseColor("#EF4444")
        ExecutionState.IDLE -> Color.parseColor("#6366F1")
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val cx = w * 0.5f
        val cy = h * 0.50f
        val fov = min(w, h) * 0.92f

        // 1. Subtle 3D Spatial Floor Grid (depth cue)
        val gridY = -1.25f
        val gridRange = 2.4f
        val step = 0.6f
        var g = -gridRange
        while (g <= gridRange + 0.01f) {
            val a = project(g, gridY, -gridRange, cx, cy, fov)
            val b = project(g, gridY, gridRange, cx, cy, fov)
            canvas.drawLine(a.first, a.second, b.first, b.second, gridPaint)

            val c = project(-gridRange, gridY, g, cx, cy, fov)
            val d = project(gridRange, gridY, g, cx, cy, fov)
            canvas.drawLine(c.first, c.second, d.first, d.second, gridPaint)
            g += step
        }

        // 2. Project all nodes
        projectedMap.clear()
        val projectedList = graph.snapshotNodes().map { node ->
            val p = project(node.position.x, node.position.y, node.position.z, cx, cy, fov)
            val proj = ProjectedNode(node, p.first, p.second, p.third, fov / p.third)
            projectedMap[node.id] = proj
            proj
        }

        // 3. Draw 3D Handoff Edges + Animated Data Packets
        val edges = graph.snapshotEdges()
        edges.forEachIndexed { idx, edge ->
            val from = projectedMap[edge.fromNodeId] ?: return@forEachIndexed
            val to = projectedMap[edge.toNodeId] ?: return@forEachIndexed
            val isHighlighted = (edge.fromNodeId == selectedNodeId || edge.toNodeId == selectedNodeId)
            canvas.drawLine(from.sx, from.sy, to.sx, to.sy, if (isHighlighted) edgeActivePaint else edgePaint)

            val t = ((phase * 0.45f + idx * 0.21f) % 1.0f)
            val px = from.sx + (to.sx - from.sx) * t
            val py = from.sy + (to.sy - from.sy) * t
            packetPaint.color = if (isHighlighted) Color.parseColor("#F5C451") else Color.parseColor("#818CF8")
            canvas.drawCircle(px, py, if (isHighlighted) 6.5f else 4.5f, packetPaint)
        }

        // 4. Depth-sort nodes (back to front) and render glowing 3D spheres
        val sorted = projectedList.sortedByDescending { it.depth }
        for (p in sorted) {
            val accent = stateColor(p.node.state)
            val pulse = 1.0f + 0.08f * sin(phase * 3.0f + p.node.id.hashCode())
            val radius = (p.scale * 0.145f).coerceIn(22f, 52f)
            val haloRadius = max(2f, radius * 2.15f * pulse)

            haloPaint.shader = RadialGradient(
                p.sx, p.sy, haloRadius,
                intArrayOf(
                    Color.argb(120, Color.red(accent), Color.green(accent), Color.blue(accent)),
                    Color.argb(0, Color.red(accent), Color.green(accent), Color.blue(accent))
                ),
                floatArrayOf(0.15f, 1.0f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(p.sx, p.sy, haloRadius, haloPaint)

            // Dark-glass core sphere
            canvas.drawCircle(p.sx, p.sy, radius, corePaint)

            // State ring
            ringPaint.color = accent
            canvas.drawCircle(p.sx, p.sy, radius, ringPaint)

            // Inner specular dot
            packetPaint.color = accent
            canvas.drawCircle(p.sx, p.sy, radius * 0.28f, packetPaint)

            // Gold selection reticle
            if (p.node.id == selectedNodeId) {
                canvas.drawCircle(p.sx, p.sy, radius + 9f, selectRingPaint)
            }

            // Crisp floating label
            labelPaint.textSize = (radius * 0.62f).coerceIn(18f, 26f)
            subLabelPaint.textSize = (radius * 0.44f).coerceIn(14f, 18f)
            canvas.drawText(p.node.name, p.sx, p.sy + radius + 28f, labelPaint)
            canvas.drawText("${p.node.state}  |  ${p.node.tokenBudgetUsed} tok", p.sx, p.sy + radius + 48f, subLabelPaint)
        }

        // 5. Advance animation frame (60 FPS)
        phase += 0.016f
        if (autoOrbit && !isDragging) {
            yaw += 0.0055f
        }
        postInvalidateOnAnimation()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                lastX = event.x
                lastY = event.y
                isDragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastX
                val dy = event.y - lastY
                if (hypot((event.x - downX).toDouble(), (event.y - downY).toDouble()) > 12.0) {
                    isDragging = true
                }
                if (isDragging) {
                    yaw += dx * 0.007f
                    pitch = (pitch + dy * 0.005f).coerceIn(-0.85f, 0.85f)
                }
                lastX = event.x
                lastY = event.y
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!isDragging) {
                    val hit = projectedMap.values
                        .minByOrNull { hypot((it.sx - event.x).toDouble(), (it.sy - event.y).toDouble()) }
                    if (hit != null && hypot((hit.sx - event.x).toDouble(), (hit.sy - event.y).toDouble()) <= 78.0) {
                        selectedNodeId = hit.node.id
                        onNodeSelected?.invoke(hit.node)
                        invalidate()
                    }
                }
                isDragging = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}