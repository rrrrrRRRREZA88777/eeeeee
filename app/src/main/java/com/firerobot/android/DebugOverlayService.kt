package com.firerobot.android

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager

/** Transparent, non-touchable live diagnostics layer. All points are display pixels. */
class DebugOverlayService : Service() {
    companion object {
        @Volatile private var overlay: DiagnosticView? = null
        fun publish(state: OverlayState) { overlay?.post { overlay?.state = state; overlay?.invalidate() } }
    }
    private lateinit var wm: WindowManager
    private var view: DiagnosticView? = null
    override fun onCreate() {
        super.onCreate(); wm=getSystemService(WINDOW_SERVICE) as WindowManager
        val v=DiagnosticView(this); view=v; overlay=v
        val p=WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply { gravity=Gravity.TOP or Gravity.START }
        wm.addView(v,p)
    }
    override fun onDestroy() { view?.let { try { wm.removeView(it) } catch (_:Throwable) {} }; if(overlay===view) overlay=null; view=null; super.onDestroy() }
    override fun onBind(intent:Intent?):IBinder?=null
}

data class OverlayState(
    val pivotX:Float=0f,val pivotY:Float=0f,val tipX:Float=0f,val tipY:Float=0f,
    val targetX:Float=0f,val targetY:Float=0f,val hoseDetected:Boolean=false,val targetFound:Boolean=false,
    val hoseAngle:Float=0f,val targetAngle:Float=0f,val error:Float=0f,val status:String="WAITING",
    val confidence:Float=0f,val fps:Float=0f,val processingMs:Float=0f,val memoryMb:Float=0f,
    val frameStability:Float=0f,val javaMemoryMb:Float=0f
)
private class DiagnosticView(context:Context):View(context) {
    @Volatile var state=OverlayState()
    private val hose=Paint(3).apply { color=Color.GREEN;strokeWidth=5f;style=Paint.Style.STROKE }
    private val ideal=Paint(3).apply { color=Color.CYAN;strokeWidth=4f;style=Paint.Style.STROKE }
    private val pivot=Paint(3).apply { color=0xFFFF00FF.toInt();style=Paint.Style.FILL }
    private val tip=Paint(3).apply { color=Color.RED;style=Paint.Style.FILL }
    private val target=Paint(3).apply { color=Color.YELLOW;style=Paint.Style.STROKE;strokeWidth=4f }
    private val text=Paint(3).apply { color=Color.WHITE;textSize=30f;setShadowLayer(5f,1f,1f,Color.BLACK) }
    override fun onDraw(c:Canvas) { super.onDraw(c); val s=state
        if(s.hoseDetected){c.drawLine(s.pivotX,s.pivotY,s.tipX,s.tipY,hose);c.drawCircle(s.pivotX,s.pivotY,9f,pivot);c.drawCircle(s.tipX,s.tipY,8f,tip)}
        if(s.targetFound){c.drawLine(s.pivotX,s.pivotY,s.targetX,s.targetY,ideal);c.drawCircle(s.targetX,s.targetY,12f,target)}
        c.drawText("HOSE ${if(s.hoseDetected)"${s.hoseAngle.toInt()}°" else "LOST"}  TARGET ${if(s.targetFound)"${s.targetAngle.toInt()}°" else "NONE"}  Δ ${s.error.toInt()}°",18f,42f,text)
        c.drawText(s.status,18f,80f,text)
        c.drawText("FPS ${"%.1f".format(s.fps)}  VISION ${"%.1f".format(s.processingMs)}ms  CONF ${"%.0f".format(s.confidence*100)}%",18f,118f,text)
        c.drawText("NATIVE ${"%.0f".format(s.memoryMb)}MB  JAVA ${"%.0f".format(s.javaMemoryMb)}MB  STABLE ${"%.0f".format(s.frameStability*100)}%",18f,154f,text)
    }
}
