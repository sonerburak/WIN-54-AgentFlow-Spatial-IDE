package com.agentflow.spatialide

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.agentflow.spatialide.core.AgentNodeGraph
import com.agentflow.spatialide.core.ExecutionState
import com.agentflow.spatialide.ui.SpatialSwarmView

class MainActivity : AppCompatActivity() {

    private lateinit var swarmGraph: AgentNodeGraph
    private lateinit var swarmView: SpatialSwarmView

    private lateinit var healthBadge: TextView
    private lateinit var tokensValue: TextView
    private lateinit var tickValue: TextView
    private lateinit var inspectorTitle: TextView
    private lateinit var inspectorMeta: TextView
    private lateinit var inspectorDetails: TextView
    private lateinit var orbitBtn: TextView

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private fun glassCard(fillHex: String, strokeHex: String, radiusDp: Int = 14, strokeDp: Int = 1): GradientDrawable =
        GradientDrawable().apply {
            setColor(Color.parseColor(fillHex))
            setStroke(dp(strokeDp), Color.parseColor(strokeHex))
            cornerRadius = dp(radiusDp).toFloat()
        }

    private fun makeActionButton(label: String, strokeHex: String, textHex: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(textHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = glassCard("#141E33", strokeHex, 10, 1)
            setPadding(dp(10), dp(11), dp(10), dp(11))
            setOnClickListener { onClick() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        swarmGraph = AgentNodeGraph.createStarterSwarm()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#050811"))
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }

        // LEFT: Golden Ratio 1.618f Interactive 3D Spatial Viewport
        val leftFrame = FrameLayout(this).apply {
            background = glassCard("#070B14", "#243054", 18, 1)
            clipToOutline = true
        }
        val leftParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.618f).apply {
            marginEnd = dp(12)
        }

        swarmView = SpatialSwarmView(this, swarmGraph).apply {
            onNodeSelected = { refreshHud() }
        }
        leftFrame.addView(swarmView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))

        // Top-left floating Spatial HUD Title Pill
        val titlePill = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassCard("#CC0D1426", "#3B4A78", 12, 1)
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        titlePill.addView(TextView(this).apply {
            text = "AGENTFLOW SPATIAL IDE  //  WIN-54"
            setTextColor(Color.parseColor("#F5C451"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
        })
        titlePill.addView(TextView(this).apply {
            text = "PICO OS 6 Spatial Swarm Command Center  |  5 Active Nodes"
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        })
        leftFrame.addView(titlePill, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.START
        ).apply { setMargins(dp(14), dp(14), dp(14), dp(14)) })

        // Bottom-left gesture hint pill
        val hintPill = TextView(this).apply {
            text = "60 FPS 3D HUD   |   DRAG TO ORBIT   |   TAP NODE TO INSPECT"
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            background = glassCard("#B30B1222", "#2A3656", 10, 1)
            setPadding(dp(12), dp(7), dp(12), dp(7))
        }
        leftFrame.addView(hintPill, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.START
        ).apply { setMargins(dp(14), dp(14), dp(14), dp(14)) })

        root.addView(leftFrame, leftParams)

        // RIGHT: Golden Ratio 1.0f Glassmorphic Command & Inspector Deck
        val rightDeck = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassCard("#0D1424", "#283558", 18, 1)
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        val rightParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.0f)

        // Deck Header + Health Pill
        val deckHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        deckHeader.addView(TextView(this).apply {
            text = "SWARM TELEMETRY"
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        healthBadge = TextView(this).apply {
            text = "OPTIMAL"
            setTextColor(Color.parseColor("#10B981"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            background = glassCard("#122624", "#10B981", 8, 1)
            setPadding(dp(10), dp(4), dp(10), dp(4))
        }
        deckHeader.addView(healthBadge)
        rightDeck.addView(deckHeader)

        // Metrics Row (Tokens + Tick)
        val metricsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val metricsParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(12) }

        fun makeMetricBox(title: String, valueColor: String): Pair<LinearLayout, TextView> {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = glassCard("#111B30", "#243154", 12, 1)
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
            box.addView(TextView(this).apply {
                text = title
                setTextColor(Color.parseColor("#94A3B8"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            })
            val v = TextView(this).apply {
                text = "0"
                setTextColor(Color.parseColor(valueColor))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                typeface = Typeface.DEFAULT_BOLD
            }
            box.addView(v)
            return Pair(box, v)
        }

        val (tokBox, tokVal) = makeMetricBox("TOKEN BURN", "#F5C451")
        tokensValue = tokVal
        val (tickBox, tVal) = makeMetricBox("SWARM TICKS", "#818CF8")
        tickValue = tVal

        metricsRow.addView(tokBox, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
        metricsRow.addView(tickBox, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        rightDeck.addView(metricsRow, metricsParams)

        // Selected Node Inspector Card
        val inspectorCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassCard("#111B30", "#31416B", 14, 1)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        inspectorCard.addView(TextView(this).apply {
            text = "SELECTED SPATIAL NODE"
            setTextColor(Color.parseColor("#6366F1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
        })
        inspectorTitle = TextView(this).apply {
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(2))
        }
        inspectorMeta = TextView(this).apply {
            setTextColor(Color.parseColor("#F5C451"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
        }
        inspectorDetails = TextView(this).apply {
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setLineSpacing(dp(3).toFloat(), 1.0f)
            setPadding(0, dp(8), 0, 0)
        }
        inspectorCard.addView(inspectorTitle)
        inspectorCard.addView(inspectorMeta)
        inspectorCard.addView(inspectorDetails)

        rightDeck.addView(inspectorCard, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ).apply { topMargin = dp(12); bottomMargin = dp(12) })

        // Action Controls Grid (2x2)
        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val btnTick = makeActionButton("RUN SWARM TICK", "#F5C451", "#F5C451") {
            swarmGraph.simulateTick()
            refreshHud()
        }
        val btnBlocker = makeActionButton("INJECT BLOCKER", "#F59E0B", "#F59E0B") {
            swarmGraph.injectBlocker()
            swarmView.selectedNodeId = "qa-01"
            refreshHud()
        }
        row1.addView(btnTick, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
        row1.addView(btnBlocker, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        rightDeck.addView(row1)

        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val btnHeal = makeActionButton("AUTO-HEAL SWARM", "#10B981", "#10B981") {
            swarmGraph.healAll()
            refreshHud()
        }
        orbitBtn = makeActionButton("ORBIT: ON", "#6366F1", "#A5B4FC") {
            swarmView.autoOrbit = !swarmView.autoOrbit
            refreshHud()
        }
        row2.addView(btnHeal, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
        row2.addView(orbitBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        rightDeck.addView(row2, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })

        root.addView(rightDeck, rightParams)
        setContentView(root)
        refreshHud()
    }

    private fun refreshHud() {
        val health = swarmGraph.healthLabel()
        healthBadge.text = health
        val (hText, hBg, hStroke) = when (health) {
            "CRITICAL" -> Triple("#EF4444", "#2B1218", "#EF4444")
            "DEGRADED" -> Triple("#F59E0B", "#2B1F10", "#F59E0B")
            else -> Triple("#10B981", "#102822", "#10B981")
        }
        healthBadge.setTextColor(Color.parseColor(hText))
        healthBadge.background = glassCard(hBg, hStroke, 8, 1)

        tokensValue.text = "${swarmGraph.totalTokensUsed()} tok"
        tickValue.text = "#${swarmGraph.tickCount}"
        orbitBtn.text = if (swarmView.autoOrbit) "ORBIT: ON" else "ORBIT: OFF"

        val node = swarmGraph.getNode(swarmView.selectedNodeId) ?: swarmGraph.snapshotNodes().first()
        inspectorTitle.text = node.name
        inspectorMeta.text = "${node.role}  |  STATE: ${node.state}"
        val metaColor = when (node.state) {
            ExecutionState.RUNNING -> "#F5C451"
            ExecutionState.VERIFIED -> "#10B981"
            ExecutionState.BLOCKED -> "#F59E0B"
            ExecutionState.FAILED -> "#EF4444"
            ExecutionState.IDLE -> "#818CF8"
        }
        inspectorMeta.setTextColor(Color.parseColor(metaColor))

        val channels = swarmGraph.edgesFor(node.id).joinToString("\n") { e ->
            val arrow = if (e.fromNodeId == node.id) "OUT -> ${e.toNodeId}" else "IN  <- ${e.fromNodeId}"
            "  [$arrow] ${e.channel}"
        }
        inspectorDetails.text = buildString {
            appendLine("Node ID: ${node.id}")
            appendLine("3D Pos : (x=${node.position.x}, y=${node.position.y}, z=${node.position.z})")
            appendLine("Budget : ${node.tokenBudgetUsed} tokens")
            appendLine("")
            appendLine("Active Handoff Channels:")
            append(if (channels.isNotEmpty()) channels else "  None")
        }

        swarmView.invalidate()
    }
}