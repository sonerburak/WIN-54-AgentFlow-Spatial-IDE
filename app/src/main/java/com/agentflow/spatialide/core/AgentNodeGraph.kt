package com.agentflow.spatialide.core

enum class AgentRole {
    ORCHESTRATOR,
    CODER,
    AUDITOR,
    MEMORY_SYNC,
    ASSET_FORGE
}

enum class ExecutionState {
    IDLE,
    RUNNING,
    BLOCKED,
    VERIFIED,
    FAILED
}

data class SpatialCoord(
    val x: Float,
    val y: Float,
    val z: Float
)

data class AgentNode(
    val id: String,
    val name: String,
    val role: AgentRole,
    val position: SpatialCoord,
    val state: ExecutionState = ExecutionState.IDLE,
    val tokenBudgetUsed: Int = 0
)

data class AgentEdge(
    val fromNodeId: String,
    val toNodeId: String,
    val channel: String
)

class AgentNodeGraph {
    private val nodes = linkedMapOf<String, AgentNode>()
    private val edges = mutableListOf<AgentEdge>()
    var tickCount: Int = 1
        private set

    fun registerNode(node: AgentNode) {
        nodes[node.id] = node
    }

    fun connect(fromId: String, toId: String, channel: String = "task-handoff") {
        require(nodes.containsKey(fromId) && nodes.containsKey(toId)) {
            "Both nodes must be registered before connecting: $fromId -> $toId"
        }
        edges.add(AgentEdge(fromId, toId, channel))
    }

    fun getNode(id: String): AgentNode? = nodes[id]
    fun snapshotNodes(): List<AgentNode> = nodes.values.toList()
    fun snapshotEdges(): List<AgentEdge> = edges.toList()

    fun edgesFor(nodeId: String): List<AgentEdge> =
        edges.filter { it.fromNodeId == nodeId || it.toNodeId == nodeId }

    fun totalTokensUsed(): Int = nodes.values.sumOf { it.tokenBudgetUsed }

    fun healthLabel(): String {
        val list = nodes.values
        return when {
            list.any { it.state == ExecutionState.FAILED } -> "CRITICAL"
            list.any { it.state == ExecutionState.BLOCKED } -> "DEGRADED"
            else -> "OPTIMAL"
        }
    }

    fun simulateTick() {
        tickCount++
        val keys = nodes.keys.toList()
        for (key in keys) {
            val n = nodes[key] ?: continue
            val delta = when (n.role) {
                AgentRole.ORCHESTRATOR -> 420
                AgentRole.CODER -> 860
                AgentRole.AUDITOR -> 510
                AgentRole.ASSET_FORGE -> 340
                AgentRole.MEMORY_SYNC -> 180
            }
            val nextState = when {
                n.state == ExecutionState.BLOCKED -> ExecutionState.BLOCKED
                n.role == AgentRole.MEMORY_SYNC -> ExecutionState.VERIFIED
                tickCount % 3 == 0 && n.role == AgentRole.AUDITOR -> ExecutionState.VERIFIED
                else -> ExecutionState.RUNNING
            }
            nodes[key] = n.copy(
                state = nextState,
                tokenBudgetUsed = n.tokenBudgetUsed + delta
            )
        }
    }

    fun injectBlocker() {
        val target = nodes["qa-01"] ?: nodes.values.firstOrNull() ?: return
        nodes[target.id] = target.copy(
            state = ExecutionState.BLOCKED,
            tokenBudgetUsed = target.tokenBudgetUsed + 650
        )
        val coder = nodes["code-01"]
        if (coder != null) {
            nodes[coder.id] = coder.copy(state = ExecutionState.FAILED)
        }
    }

    fun healAll() {
        val keys = nodes.keys.toList()
        for (key in keys) {
            val n = nodes[key] ?: continue
            val healedState = if (n.role == AgentRole.MEMORY_SYNC || n.role == AgentRole.AUDITOR) {
                ExecutionState.VERIFIED
            } else {
                ExecutionState.RUNNING
            }
            nodes[key] = n.copy(state = healedState)
        }
    }

    companion object {
        fun createStarterSwarm(): AgentNodeGraph {
            val graph = AgentNodeGraph()
            graph.registerNode(AgentNode("orch-01", "Swarm Commander", AgentRole.ORCHESTRATOR, SpatialCoord(0.0f, 0.95f, 0.0f), ExecutionState.RUNNING, 3420))
            graph.registerNode(AgentNode("code-01", "Kotlin Spatial Builder", AgentRole.CODER, SpatialCoord(-1.25f, 0.10f, 0.55f), ExecutionState.RUNNING, 6180))
            graph.registerNode(AgentNode("qa-01", "Adversarial Auditor", AgentRole.AUDITOR, SpatialCoord(1.25f, 0.10f, 0.55f), ExecutionState.VERIFIED, 2890))
            graph.registerNode(AgentNode("asset-01", "Tripo 3D Asset Forge", AgentRole.ASSET_FORGE, SpatialCoord(0.95f, -0.35f, -0.95f), ExecutionState.IDLE, 1540))
            graph.registerNode(AgentNode("mem-01", "Amigdala Memory Sync", AgentRole.MEMORY_SYNC, SpatialCoord(-0.85f, -0.75f, -0.65f), ExecutionState.VERIFIED, 1120))

            graph.connect("orch-01", "code-01", "build-spec")
            graph.connect("orch-01", "asset-01", "glb-request")
            graph.connect("code-01", "qa-01", "audit-gate")
            graph.connect("asset-01", "code-01", "pbr-mesh")
            graph.connect("qa-01", "mem-01", "lesson-commit")
            graph.connect("mem-01", "orch-01", "context-recall")
            return graph
        }
    }
}