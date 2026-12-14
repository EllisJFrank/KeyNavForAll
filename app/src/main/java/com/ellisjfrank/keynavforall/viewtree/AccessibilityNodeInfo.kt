package com.ellisjfrank.keynavforall.viewtree

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo


val AccessibilityNodeInfo.bounds: Rect
    get() {
        val bounds = Rect()
        this.getBoundsInScreen(bounds)
        return bounds
    }

val AccessibilityNodeInfo.windowBounds: Rect
    get() {
        val bounds = Rect()
        this.window.getBoundsInScreen(bounds)
        return bounds
    }

val AccessibilityNodeInfo.children: List<AccessibilityNodeInfo>
    get() {
        val list = mutableListOf<AccessibilityNodeInfo>()

        for ( index in 0 until childCount ) {
            val child = getChild(index) ?: continue

            list.add(child)
        }

        return list
    }

val AccessibilityNodeInfo.siblings: List<AccessibilityNodeInfo>
    get() {
        parent ?: return listOf()
        val list = mutableListOf<AccessibilityNodeInfo>()
        list.addAll(parent.children)
        list.remove(this)

        return list
    }

val AccessibilityNodeInfo.isInteractable: Boolean
    get() {
        val focusableChildrenCount = findAllClickableChildren().count()

        return focusableChildrenCount >= 1 || isClickable
    }

val AccessibilityNodeInfo.interactableChildCount: Int
    get() {
        var interactableChildCount = 0

        for (child in children) {
            if (child.isInteractable) {
                interactableChildCount++
            }
        }

        return interactableChildCount
    }

val AccessibilityNodeInfo.isAccessibilityScrollable: Boolean
    get() {
        return actionList.contains(
            AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD
        ) || actionList.contains(
            AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD
        )
    }

// finding focusable nodes in a direction is done by creating a rectangle from the node's edge to the
// screen edge, finding any nodes that intersect with that triangle, then picking the closest one

fun AccessibilityNodeInfo.findFocusableUp(): AccessibilityNodeInfo? {
    val searchBounds = Rect(
        bounds.left,
        windowBounds.top,
        bounds.right,
        bounds.top
    )

    val wideSearchBounds = Rect(
        windowBounds.left,
        windowBounds.top,
        windowBounds.right,
        bounds.top
    )

    return findFocusableInBounds(
        searchBounds,
        wideSearchBounds
    ) { node ->
        bounds.top - node.bounds.bottom
    }
}

fun AccessibilityNodeInfo.findFocusableDown(): AccessibilityNodeInfo? {
    val searchBounds = Rect(
        bounds.left,
        bounds.bottom,
        bounds.right,
        windowBounds.bottom,
    )

    val wideSearchBounds = Rect(
        windowBounds.left,
        bounds.bottom,
        windowBounds.right,
        windowBounds.bottom,
    )

    return findFocusableInBounds(
        searchBounds,
        wideSearchBounds
    ) { node ->
        node.bounds.top - bounds.bottom
    }
}

fun AccessibilityNodeInfo.findFocusableLeft(): AccessibilityNodeInfo? {
    val searchBounds = Rect(
        windowBounds.left,
        bounds.top,
        bounds.left,
        bounds.bottom,
    )

    val wideSearchBounds = Rect(
        windowBounds.left,
        windowBounds.top,
        bounds.left,
        windowBounds.bottom
    )

    return findFocusableInBounds(
        searchBounds,
        wideSearchBounds,
    ) { node ->
        bounds.left - node.bounds.right
    }
}

fun AccessibilityNodeInfo.findFocusableRight(): AccessibilityNodeInfo? {
    val searchBounds = Rect(
        bounds.right,
        bounds.top,
        windowBounds.right,
        bounds.bottom
    )

    val wideSearchBounds = Rect(
        bounds.right,
        windowBounds.top,
        windowBounds.right,
        windowBounds.bottom
    )

    return findFocusableInBounds(
        searchBounds,
        wideSearchBounds
    ) { node ->
        node.bounds.left - bounds.right
    }
}

private fun AccessibilityNodeInfo.findFocusableInBounds(
    searchBounds: Rect,
    wideSearchBounds: Rect?,
    // How to calculate distance between this node and a potential focus target
    distanceCalculator: (node: AccessibilityNodeInfo) -> Int
): AccessibilityNodeInfo? {
    // First, find closest sibling in bounds or wide bounds
    val closestSibling = findFocusableInBoundsOutOf(
        siblings,
        searchBounds,
        wideSearchBounds,
        distanceCalculator,
    )

    if (closestSibling != null) {
        return closestSibling
    }

    // If there were no matching siblings, check ommers
    val grandparent = findUsefulParent()?.findUsefulParent()
    val ommers = grandparent?.children.orEmpty()

    val closestOmmer = findFocusableInBoundsOutOf(
        ommers,
        searchBounds,
        wideSearchBounds,
        distanceCalculator
    )

    return closestOmmer
}

private fun AccessibilityNodeInfo.findFocusableInBoundsOutOf(
    nodes: List<AccessibilityNodeInfo>,
    searchBounds: Rect,
    wideSearchBounds: Rect?,
    distanceCalculator: (node: AccessibilityNodeInfo) -> Int
): AccessibilityNodeInfo? {
    val nodesInBounds = nodes.filter { node ->
        node.intersects(searchBounds)
    }

    val closestNode = findClosestInteractableNode(
        nodesInBounds,
        distanceCalculator
    )

    if (closestNode == null && wideSearchBounds != null) {
        return findFocusableInBoundsOutOf(
            nodes,
            wideSearchBounds,
            null,
            distanceCalculator
        )
    }

    return closestNode
}

fun AccessibilityNodeInfo.getRoot(): AccessibilityNodeInfo {
    if (parent == null) {
        return this
    }

    return parent.getRoot()
}

private fun AccessibilityNodeInfo.intersects(rect: Rect?): Boolean {
    rect ?: return false

    return rect.intersects(
        bounds.left,
        bounds.top,
        bounds.right,
        bounds.bottom,
    )
}

private fun AccessibilityNodeInfo.findClosestInteractableNode(
    nodes: List<AccessibilityNodeInfo>?,
    distanceCalculator: (node: AccessibilityNodeInfo) -> Int
): AccessibilityNodeInfo? {
    nodes ?: return null
    var closestNode: AccessibilityNodeInfo? = null

    for (node in nodes) {
        // Do not choose a node that intersects with this node
        // This helps with clickable views that take up the entire screen and are just there
        // to help touch screen users escape pop up windows.
//        if (node.intersects(bounds)) {
//            continue
//        }

        if (closestNode == null) {
            if (node.isInteractable) {
                closestNode = node
            }
            continue
        }

        val closestNodeDistance = distanceCalculator(closestNode)
        val currentNodeDistance = distanceCalculator(node)

        if (
            currentNodeDistance < closestNodeDistance
            && node.isInteractable
        ) {
            closestNode = node
        }
    }

    return closestNode
}

// "useful" parents are considered parents that have more than one child.
// If a node only has one child, that node may as well be skipped
fun AccessibilityNodeInfo.findUsefulParent(): AccessibilityNodeInfo? {
    parent ?: return null

    if ( parent.childCount > 1 ) {
        return parent
    } else {
        return parent.findUsefulParent()
    }
}

// Find's a child (or this) that is either a leaf, or has more than one node
fun AccessibilityNodeInfo.findUsefulChild(): AccessibilityNodeInfo? {
    for ( child in children ) {
        if (child.isUseful()) return child

        val usefulGrandchild = child.findUsefulChild()

        if (usefulGrandchild != null) return usefulGrandchild
    }

    return null
}

fun AccessibilityNodeInfo.isUseful(): Boolean {
    return childCount != 1 || isClickable
}

fun AccessibilityNodeInfo.findScrollableParent(): AccessibilityNodeInfo? {
    return if (isAccessibilityScrollable) {
        this
    } else {
        parent?.findScrollableParent()
    }
}

fun AccessibilityNodeInfo.findFirstInteractableChild(): AccessibilityNodeInfo? {
    for (child in children) {
        if (child.isInteractable && child.isVisibleToUser) {
            return child
        }

        val focusableChild = child.findFirstInteractableChild()
        if (focusableChild != null) {
            return focusableChild
        }
    }

    if (this.isInteractable) return this

    return null
}

fun AccessibilityNodeInfo.findAllClickableChildren(): List<AccessibilityNodeInfo> {
    val clickableChildren = mutableListOf<AccessibilityNodeInfo>()

    for (child in children) {
        if (child.isClickable) {
            clickableChildren.add(child)
        }
        clickableChildren.addAll(child.findAllClickableChildren())
    }

    return clickableChildren
}