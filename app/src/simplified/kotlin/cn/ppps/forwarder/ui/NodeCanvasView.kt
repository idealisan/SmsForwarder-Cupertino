package cn.ppps.forwarder.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PointF
import android.graphics.RectF
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.core.content.ContextCompat
import cn.ppps.forwarder.R
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class SourceNode(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconRes: Int,
    val enabled: Boolean
)

data class TargetNode(
    val channelId: Long,
    val title: String,
    val subtitle: String,
    val iconRes: Int,
    val configured: Boolean,
    val enabled: Boolean
)

data class NodeConnection(
    val ruleId: Long,
    val sourceId: String,
    val channelId: Long,
    val enabled: Boolean
)

class NodeCanvasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    interface Listener {
        fun onConnect(sourceId: String, channelId: Long)
        fun onConnectToNewTarget(sourceId: String)
        fun onTargetClick(channelId: Long)
        fun onAddTarget()
        fun onConnectionClick(ruleId: Long)
        fun onSourceClick(sourceId: String)
    }

    var listener: Listener? = null

    private val density = resources.displayMetrics.density
    private val scaledDensity = resources.displayMetrics.scaledDensity
    private fun dp(value: Float): Float = value * density
    private fun sp(value: Float): Float = value * scaledDensity

    private val nodeWidth = dp(132f)
    private val nodeHeight = dp(78f)
    private val nodeGap = dp(14f)
    private val topOffset = dp(58f)
    private val sideMargin = dp(14f)
    private val corner = dp(14f)
    private val portRadius = dp(7f)
    private val portTouchRadius = dp(28f)

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1.2f)
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(3f)
        strokeCap = Paint.Cap.ROUND
    }
    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(15f)
        isFakeBoldText = true
    }
    private val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(12f)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(13f)
        isFakeBoldText = true
    }

    private var sources: List<SourceNode> = emptyList()
    private var targets: List<TargetNode> = emptyList()
    private var connections: List<NodeConnection> = emptyList()

    private val sourceRects = mutableMapOf<String, RectF>()
    private val targetRects = mutableMapOf<Long, RectF>()
    private val addTargetRect = RectF()
    private val connectionPaths = mutableMapOf<Long, Path>()

    private var contentHeight = 0f
    private var scrollOffset = 0f

    private var connecting = false
    private var connectSourceId: String? = null
    private val pendingPoint = PointF()
    private var pendingOverTarget = false
    private var pendingOverAddTarget = false

    private var downY = 0f
    private var lastY = 0f
    private var downTime = 0L
    private var scrolling = false
    private var downTargetId: Long? = null
    private var downSourceId: String? = null
    private var downConnectionId: Long? = null
    private var downOnAddTarget = false

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    init {
        isClickable = true
    }

    fun setData(
        sources: List<SourceNode>,
        targets: List<TargetNode>,
        connections: List<NodeConnection>
    ) {
        this.sources = sources
        this.targets = targets
        this.connections = connections
        rebuildLayout()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildLayout()
    }

    private fun rebuildLayout() {
        sourceRects.clear()
        targetRects.clear()
        connectionPaths.clear()
        if (width == 0) return

        val left = sideMargin
        val right = width - sideMargin - nodeWidth
        sources.forEachIndexed { index, source ->
            val top = topOffset + index * (nodeHeight + nodeGap)
            sourceRects[source.id] = RectF(left, top, left + nodeWidth, top + nodeHeight)
        }
        targets.forEachIndexed { index, target ->
            val top = topOffset + index * (nodeHeight + nodeGap)
            targetRects[target.channelId] = RectF(right, top, right + nodeWidth, top + nodeHeight)
        }
        val addTop = topOffset + targets.size * (nodeHeight + nodeGap)
        addTargetRect.set(right, addTop, right + nodeWidth, addTop + nodeHeight)

        val rows = max(sources.size, targets.size + 1)
        contentHeight = topOffset + rows * (nodeHeight + nodeGap) + dp(104f)
        clampScroll()
        rebuildConnectionPaths()
    }

    private fun rebuildConnectionPaths() {
        connectionPaths.clear()
        val grouped = connections.groupBy { it.channelId }
        for (connection in connections) {
            val sourceRect = sourceRects[connection.sourceId] ?: continue
            val targetRect = targetRects[connection.channelId] ?: continue
            val siblings = grouped[connection.channelId].orEmpty()
            val index = siblings.indexOfFirst { it.ruleId == connection.ruleId }
            val offset = (index - (siblings.size - 1) / 2f) * dp(12f)
            val start = sourcePort(sourceRect)
            val end = targetPort(targetRect)
            val control = (end.x - start.x) * 0.45f
            connectionPaths[connection.ruleId] = Path().apply {
                moveTo(start.x, start.y)
                cubicTo(
                    start.x + control,
                    start.y + offset,
                    end.x - control,
                    end.y + offset,
                    end.x,
                    end.y
                )
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(ContextCompat.getColor(context, R.color.background))
        drawLabels(canvas)

        canvas.save()
        canvas.clipRect(0f, topOffset - dp(8f), width.toFloat(), height.toFloat())
        canvas.translate(0f, -scrollOffset)
        drawConnections(canvas)
        drawPendingConnection(canvas)

        for (source in sources) {
            val rect = sourceRects[source.id] ?: continue
            drawNode(
                canvas = canvas,
                rect = rect,
                title = source.title,
                subtitle = source.subtitle,
                iconRes = source.iconRes,
                portOnRight = true,
                portColor = ContextCompat.getColor(context, R.color.primary),
                enabled = source.enabled,
                configured = true,
                highlighted = connecting && connectSourceId == source.id
            )
        }
        for (target in targets) {
            val rect = targetRects[target.channelId] ?: continue
            drawNode(
                canvas = canvas,
                rect = rect,
                title = target.title,
                subtitle = target.subtitle,
                iconRes = target.iconRes,
                portOnRight = false,
                portColor = ContextCompat.getColor(
                    context,
                    if (target.configured) R.color.accent else R.color.pending
                ),
                enabled = target.enabled,
                configured = target.configured,
                highlighted = connecting && pendingOverTarget &&
                    targetRects[target.channelId]?.contains(pendingPoint.x, pendingPoint.y) == true
            )
        }
        drawAddTarget(canvas)
        canvas.restore()
    }

    private fun drawLabels(canvas: Canvas) {
        labelPaint.color = ContextCompat.getColor(context, R.color.text_secondary)
        canvas.drawText(context.getString(R.string.node_sources), sideMargin, dp(31f), labelPaint)
        val label = context.getString(R.string.node_targets)
        val textWidth = labelPaint.measureText(label)
        canvas.drawText(label, width - sideMargin - textWidth, dp(31f), labelPaint)
    }

    private fun drawConnections(canvas: Canvas) {
        for (connection in connections) {
            val path = connectionPaths[connection.ruleId] ?: continue
            linePaint.color = ContextCompat.getColor(
                context,
                if (connection.enabled) R.color.primary else R.color.text_secondary
            )
            linePaint.alpha = if (connection.enabled) 230 else 110
            canvas.drawPath(path, linePaint)
        }
        linePaint.alpha = 255
    }

    private fun drawPendingConnection(canvas: Canvas) {
        if (!connecting) return
        val sourceRect = sourceRects[connectSourceId] ?: return
        val start = sourcePort(sourceRect)
        val end = pendingPoint
        val control = (end.x - start.x) * 0.45f
        val path = Path().apply {
            moveTo(start.x, start.y)
            cubicTo(start.x + control, start.y, end.x - control, end.y, end.x, end.y)
        }
        linePaint.color = ContextCompat.getColor(context, R.color.primary)
        linePaint.alpha = 190
        linePaint.pathEffect = android.graphics.DashPathEffect(
            floatArrayOf(dp(8f), dp(6f)),
            0f
        )
        canvas.drawPath(path, linePaint)
        linePaint.pathEffect = null
        linePaint.alpha = 255
    }

    private fun drawNode(
        canvas: Canvas,
        rect: RectF,
        title: String,
        subtitle: String,
        iconRes: Int,
        portOnRight: Boolean,
        portColor: Int,
        enabled: Boolean,
        configured: Boolean,
        highlighted: Boolean
    ) {
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = ContextCompat.getColor(context, R.color.surface)
        canvas.drawRoundRect(rect, corner, corner, fillPaint)

        strokePaint.color = ContextCompat.getColor(
            context,
            when {
                highlighted -> R.color.primary
                !configured -> R.color.pending
                else -> R.color.divider
            }
        )
        strokePaint.strokeWidth = dp(if (highlighted) 2.5f else 1.2f)
        canvas.drawRoundRect(rect, corner, corner, strokePaint)
        strokePaint.strokeWidth = dp(1.2f)

        val icon = ContextCompat.getDrawable(context, iconRes)
        val iconSize = dp(30f).toInt()
        val iconLeft = (rect.left + dp(12f)).toInt()
        val iconTop = (rect.centerY() - iconSize / 2f).toInt()
        icon?.setBounds(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize)
        icon?.alpha = if (enabled) 255 else 110
        icon?.draw(canvas)

        val textLeft = rect.left + dp(52f)
        val textWidth = rect.right - textLeft - dp(12f)
        titlePaint.color = ContextCompat.getColor(context, R.color.text_primary)
        titlePaint.alpha = if (enabled) 255 else 120
        val titleText = TextUtils.ellipsize(
            title,
            titlePaint,
            textWidth,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(titleText, textLeft, rect.top + dp(31f), titlePaint)

        subtitlePaint.color = ContextCompat.getColor(context, R.color.text_secondary)
        subtitlePaint.alpha = if (enabled) 255 else 120
        val subtitleText = TextUtils.ellipsize(
            subtitle,
            subtitlePaint,
            textWidth,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(subtitleText, textLeft, rect.top + dp(53f), subtitlePaint)

        val port = if (portOnRight) sourcePort(rect) else targetPort(rect)
        fillPaint.color = portColor
        canvas.drawCircle(port.x, port.y, portRadius, fillPaint)
        strokePaint.color = ContextCompat.getColor(context, R.color.surface)
        strokePaint.strokeWidth = dp(2f)
        canvas.drawCircle(port.x, port.y, portRadius, strokePaint)
        strokePaint.strokeWidth = dp(1.2f)
    }

    private fun drawAddTarget(canvas: Canvas) {
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = ContextCompat.getColor(context, R.color.surface)
        canvas.drawRoundRect(addTargetRect, corner, corner, fillPaint)
        strokePaint.color = ContextCompat.getColor(
            context,
            if (pendingOverAddTarget) R.color.accent else R.color.primary
        )
        strokePaint.strokeWidth = dp(if (pendingOverAddTarget) 2.5f else 1.2f)
        strokePaint.pathEffect = android.graphics.DashPathEffect(
            floatArrayOf(dp(7f), dp(5f)),
            0f
        )
        canvas.drawRoundRect(addTargetRect, corner, corner, strokePaint)
        strokePaint.pathEffect = null
        strokePaint.strokeWidth = dp(1.2f)

        val icon = ContextCompat.getDrawable(context, R.drawable.ic_add)
        val iconSize = dp(28f).toInt()
        val iconLeft = (addTargetRect.left + dp(14f)).toInt()
        val iconTop = (addTargetRect.centerY() - iconSize / 2f).toInt()
        icon?.setBounds(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize)
        icon?.draw(canvas)

        val textLeft = addTargetRect.left + dp(52f)
        val textWidth = addTargetRect.right - textLeft - dp(12f)
        titlePaint.color = ContextCompat.getColor(context, R.color.primary)
        titlePaint.alpha = 255
        val title = context.getString(R.string.node_add_target)
        val titleText = TextUtils.ellipsize(
            title,
            titlePaint,
            textWidth,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(titleText, textLeft, addTargetRect.top + dp(31f), titlePaint)

        subtitlePaint.color = ContextCompat.getColor(context, R.color.text_secondary)
        subtitlePaint.alpha = 255
        val subtitle = context.getString(R.string.node_add_target_hint)
        val subtitleText = TextUtils.ellipsize(
            subtitle,
            subtitlePaint,
            textWidth,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(subtitleText, textLeft, addTargetRect.top + dp(53f), subtitlePaint)
    }

    private fun sourcePort(rect: RectF): PointF = PointF(rect.right, rect.centerY())

    private fun targetPort(rect: RectF): PointF = PointF(rect.left, rect.centerY())

    private fun sourceAt(x: Float, y: Float): String? =
        sourceRects.entries.firstOrNull { it.value.contains(x, y) }?.key

    private fun targetAt(x: Float, y: Float): Long? =
        targetRects.entries.firstOrNull { it.value.contains(x, y) }?.key

    private fun sourcePortAt(x: Float, y: Float): String? {
        for ((id, rect) in sourceRects) {
            val port = sourcePort(rect)
            if (distance(x, y, port.x, port.y) <= portTouchRadius) return id
        }
        return null
    }

    private fun connectionAt(x: Float, y: Float): Long? {
        val threshold = dp(22f)
        var bestId: Long? = null
        var bestDistance = Float.MAX_VALUE
        val point = FloatArray(2)
        for ((id, path) in connectionPaths) {
            val measure = PathMeasure(path, false)
            val length = measure.length
            if (length <= 0f) continue
            for (step in 0..24) {
                measure.getPosTan(length * step / 24f, point, null)
                val currentDistance = distance(x, y, point[0], point[1])
                if (currentDistance < bestDistance) {
                    bestDistance = currentDistance
                    bestId = id
                }
            }
        }
        return if (bestDistance <= threshold) bestId else null
    }

    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x1 - x2
        val dy = y1 - y2
        return sqrt(dx * dx + dy * dy)
    }

    private fun clampScroll() {
        val maxScroll = max(0f, contentHeight - height)
        scrollOffset = min(max(0f, scrollOffset), maxScroll)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val contentY = event.y + scrollOffset
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downY = event.y
                lastY = event.y
                downTime = System.currentTimeMillis()
                scrolling = false
                downTargetId = null
                downSourceId = null
                downConnectionId = null
                downOnAddTarget = false

                val sourceId = sourcePortAt(x, contentY)
                if (sourceId != null) {
                    connecting = true
                    connectSourceId = sourceId
                    pendingPoint.set(x, contentY)
                    pendingOverTarget = targetAt(x, contentY) != null
                    pendingOverAddTarget = addTargetRect.contains(x, contentY)
                    parent?.requestDisallowInterceptTouchEvent(true)
                    invalidate()
                    return true
                }

                downTargetId = targetAt(x, contentY)
                downSourceId = sourceAt(x, contentY)
                downOnAddTarget = addTargetRect.contains(x, contentY)
                if (downTargetId == null && downSourceId == null && !downOnAddTarget) {
                    downConnectionId = connectionAt(x, contentY)
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (connecting) {
                    val edge = dp(56f)
                    if (event.y < edge) {
                        scrollOffset -= dp(12f)
                    } else if (event.y > height - edge) {
                        scrollOffset += dp(12f)
                    }
                    clampScroll()
                    pendingPoint.set(x, event.y + scrollOffset)
                    pendingOverTarget = targetAt(x, pendingPoint.y) != null
                    pendingOverAddTarget = addTargetRect.contains(x, pendingPoint.y)
                    rebuildConnectionPaths()
                    invalidate()
                    return true
                }
                val deltaY = event.y - lastY
                if (!scrolling && abs(event.y - downY) > touchSlop) {
                    scrolling = true
                }
                if (scrolling) {
                    scrollOffset -= deltaY
                    clampScroll()
                    invalidate()
                }
                lastY = event.y
                return true
            }

            MotionEvent.ACTION_UP -> {
                if (connecting) {
                    val targetId = targetAt(x, contentY)
                    when {
                        targetId != null -> connectSourceId?.let { listener?.onConnect(it, targetId) }
                        addTargetRect.contains(x, contentY) -> {
                            connectSourceId?.let { listener?.onConnectToNewTarget(it) }
                        }
                    }
                    connecting = false
                    connectSourceId = null
                    pendingOverTarget = false
                    pendingOverAddTarget = false
                    invalidate()
                } else if (!scrolling && System.currentTimeMillis() - downTime <= 350L) {
                    performClick()
                    when {
                        downOnAddTarget && addTargetRect.contains(x, contentY) -> listener?.onAddTarget()
                        downTargetId != null && targetAt(x, contentY) == downTargetId -> {
                            downTargetId?.let { listener?.onTargetClick(it) }
                        }
                        downSourceId != null && sourceAt(x, contentY) == downSourceId -> {
                            downSourceId?.let { listener?.onSourceClick(it) }
                        }
                        downConnectionId != null -> listener?.onConnectionClick(downConnectionId!!)
                    }
                }
                resetTouch()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                connecting = false
                connectSourceId = null
                pendingOverTarget = false
                pendingOverAddTarget = false
                resetTouch()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun resetTouch() {
        scrolling = false
        downTargetId = null
        downSourceId = null
        downConnectionId = null
        downOnAddTarget = false
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}