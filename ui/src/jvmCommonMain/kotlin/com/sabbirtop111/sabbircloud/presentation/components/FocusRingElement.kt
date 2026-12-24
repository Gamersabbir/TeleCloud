package com.sabbirtop111.sabbircloud.presentation.components

import androidx.compose.runtime.MutableIntState
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw

internal data class FocusRingElement(val revision: MutableIntState) : ModifierNodeElement<FocusRingNode>() {

    override fun create() = FocusRingNode(revision)

    override fun update(node: FocusRingNode) {
        node.revision = revision
        node.invalidateDraw()
    }
}
