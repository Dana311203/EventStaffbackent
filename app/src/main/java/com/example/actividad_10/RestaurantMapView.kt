package com.example.actividad_10

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View

class RestaurantMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val streetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(200, 200, 200)
        strokeWidth = dp(6)
        style = Paint.Style.FILL
    }

    private val roadFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(245, 245, 245)
    }

    private val buildingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(207, 185, 151)
        style = Paint.Style.FILL
    }

    private val buildingStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(160, 140, 110)
        strokeWidth = dp(2)
        style = Paint.Style.STROKE
    }

    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(123, 31, 162)
        style = Paint.Style.FILL
        alpha = 60
    }

    private val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(200, 50, 50)
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(50, 50, 50)
        textSize = dp(11)
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(100, 100, 100)
        textSize = dp(9)
        textAlign = Paint.Align.CENTER
    }

    private val roadLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(80, 80, 80)
        textSize = dp(10)
        typeface = Typeface.DEFAULT_BOLD
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val pad = dp(20)

        canvas.drawColor(Color.WHITE)

        val centerX = w / 2
        val centerY = h / 2

        // horizontal road
        canvas.drawRect(0f, centerY - dp(18), w, centerY + dp(18), roadFillPaint)
        canvas.drawLine(0f, centerY, w, centerY, streetPaint)

        // vertical road
        canvas.drawRect(centerX - dp(18), 0f, centerX + dp(18), h, roadFillPaint)
        canvas.drawLine(centerX, 0f, centerX, h, streetPaint)

        // road names
        canvas.save()
        canvas.rotate(-90f, pad + dp(60), centerY)
        canvas.drawText("Av. Central", pad + dp(60), centerY - dp(22), roadLabelPaint)
        canvas.restore()
        canvas.drawText("Callejon del Sol", centerX + dp(22), h - dp(10), roadLabelPaint)

        // restaurant building (top-left quadrant)
        val bLeft = pad + dp(10)
        val bTop = pad + dp(10)
        val bRight = centerX - dp(25)
        val bBottom = centerY - dp(25)

        // highlight area around restaurant
        canvas.drawRoundRect(
            RectF(bLeft - dp(6), bTop - dp(6), bRight + dp(6), bBottom + dp(6)),
            dp(8), dp(8), highlightPaint
        )

        // building shape
        canvas.drawRoundRect(
            RectF(bLeft, bTop, bRight, bBottom),
            dp(4), dp(4), buildingPaint
        )
        canvas.drawRoundRect(
            RectF(bLeft, bTop, bRight, bBottom),
            dp(4), dp(4), buildingStroke
        )

        // roof triangle
        val roof = Path().apply {
            moveTo(bLeft - dp(4), bTop)
            lineTo((bLeft + bRight) / 2, bTop - dp(16))
            lineTo(bRight + dp(4), bTop)
            close()
        }
        canvas.drawPath(roof, buildingPaint)
        canvas.drawPath(roof, buildingStroke)

        // red marker pin
        val pinX = (bLeft + bRight) / 2
        val pinY = bBottom + dp(2)
        canvas.drawCircle(pinX, pinY, dp(6), markerPaint)
        canvas.drawCircle(pinX, pinY, dp(3), Color.WHITE.let { c ->
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c; style = Paint.Style.FILL }
        })

        // "Restaurante Central" label
        canvas.drawText("Restaurante Central", (bLeft + bRight) / 2, bBottom + dp(22), textPaint)

        // other buildings (simple rectangles)
        drawBuilding(canvas, centerX + dp(25), pad + dp(10), centerX + dp(100), centerY - dp(25), "Farmacia")
        drawBuilding(canvas, pad + dp(10), centerY + dp(25), centerX - dp(25), h - pad - dp(10), "Libreria")
        drawBuilding(canvas, centerX + dp(25), centerY + dp(25), w - pad - dp(10), h - pad - dp(10), "Cafe")

        // compass rose
        val compassX = w - dp(40)
        val compassY = dp(30)
        canvas.drawText("N", compassX, compassY - dp(14), textPaint)
        val arrow = Path().apply {
            moveTo(compassX, compassY - dp(8))
            lineTo(compassX - dp(5), compassY + dp(4))
            lineTo(compassX + dp(5), compassY + dp(4))
            close()
        }
        canvas.drawPath(arrow, markerPaint)

        // scale bar
        val scaleX = dp(20)
        val scaleY = h - dp(8)
        canvas.drawLine(scaleX, scaleY, scaleX + dp(40), scaleY, streetPaint)
        canvas.drawLine(scaleX, scaleY - dp(3), scaleX, scaleY + dp(3), streetPaint)
        canvas.drawLine(scaleX + dp(40), scaleY - dp(3), scaleX + dp(40), scaleY + dp(3), streetPaint)
        canvas.drawText("~50 m", scaleX + dp(20), scaleY - dp(6), labelPaint)
    }

    private fun drawBuilding(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, label: String) {
        canvas.drawRoundRect(RectF(left, top, right, bottom), dp(3), dp(3), buildingPaint)
        canvas.drawRoundRect(RectF(left, top, right, bottom), dp(3), dp(3), buildingStroke)
        canvas.drawText(label, (left + right) / 2, (top + bottom + dp(4)) / 2, labelPaint)
    }

    private fun dp(value: Int): Float {
        return value * resources.displayMetrics.density
    }


}
