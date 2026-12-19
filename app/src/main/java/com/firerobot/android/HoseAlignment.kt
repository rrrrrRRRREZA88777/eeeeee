package com.firerobot.android

import android.graphics.Bitmap
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import kotlin.math.*

data class HoseResult(val detected:Boolean,val pivotX:Float,val pivotY:Float,val tipX:Float,val tipY:Float,val angle:Float,val quality:Float)
data class AlignmentResult(val targetAngle:Float,val error:Float,val aligned:Boolean,val status:String)

/** Android port of the V3.5.1 Python hose-line detector (gray HSV mask + HoughLinesP). */
class HoseDetector {
    private var smoothedAngle:Double?=null
    private var consecutiveValid=0
    @Volatile private var calibratedPivot: Pair<Float, Float>? = null

    /** Calibrate pivot in normalized frame coordinates (0..1), independent of resolution. */
    fun calibratePivot(normalizedX: Float, normalizedY: Float): Boolean {
        if (!normalizedX.isFinite() || !normalizedY.isFinite() || normalizedX !in 0f..1f || normalizedY !in 0f..1f) return false
        calibratedPivot = normalizedX to normalizedY
        resetTemporalState()
        return true
    }
    fun clearPivotCalibration() { calibratedPivot = null; resetTemporalState() }
    private fun resetTemporalState() { smoothedAngle = null; consecutiveValid = 0 }

    fun analyze(bitmap:Bitmap):HoseResult {
        val rgba=Mat(); val rgb=Mat(); val hsv=Mat(); val mask=Mat(); val clean=Mat(); val lines=Mat()
        val kernel=Imgproc.getStructuringElement(Imgproc.MORPH_ELLIPSE,Size(3.0,3.0))
        try {
            Utils.bitmapToMat(bitmap,rgba)
            Imgproc.cvtColor(rgba,rgb,Imgproc.COLOR_RGBA2RGB)
            Imgproc.cvtColor(rgb,hsv,Imgproc.COLOR_RGB2HSV)
            // Exact Python V3.5.1 threshold: H 0..179, S 0..20, V 45..135 (8-bit OpenCV HSV).
            Core.inRange(hsv, org.opencv.core.Scalar(0.0,0.0,45.0), org.opencv.core.Scalar(179.0,20.0,135.0), mask)
            Imgproc.morphologyEx(mask,clean,Imgproc.MORPH_CLOSE,kernel)

            // Restrict line search to a pivot-centred ROI to suppress unrelated background lines.
            // Python V3.5.1 reference ROI: 820x1080, pivot (135,941).
            val pivot = calibratedPivot
            val px = bitmap.width * (pivot?.first?.toDouble() ?: (135.0 / 820.0))
            val py = bitmap.height * (pivot?.second?.toDouble() ?: (941.0 / 1080.0))
            val minLength=max(45.0,bitmap.width*(45.0/820.0))
            val roiRadiusX = max(100, (bitmap.width * .42).toInt())
            val roiRadiusY = max(100, (bitmap.height * .42).toInt())
            val roiRect = org.opencv.core.Rect((px.toInt()-roiRadiusX).coerceAtLeast(0),
                (py.toInt()-roiRadiusY).coerceAtLeast(0),
                (2*roiRadiusX).coerceAtMost(bitmap.width-(px.toInt()-roiRadiusX).coerceAtLeast(0)).coerceAtLeast(1),
                (2*roiRadiusY).coerceAtMost(bitmap.height-(py.toInt()-roiRadiusY).coerceAtLeast(0)).coerceAtLeast(1))
            val roi = clean.submat(roiRect)
            try { Imgproc.HoughLinesP(roi,lines,1.0,Math.PI/180.0,35,minLength,20.0) }
            finally { roi.release() }
            // Hough output is ROI-relative; restore frame coordinates below.
            var best=-1.0; var bestX=0.0; var bestY=0.0; var bestAngle=0.0
            var bestLength=0.0; var bestDistance=Double.MAX_VALUE
            for(i in 0 until lines.rows()) {
                val a=lines.get(i,0)?:continue
                if(a.size<4) continue
                val x1=a[0]+roiRect.x; val y1=a[1]+roiRect.y; val x2=a[2]+roiRect.x; val y2=a[3]+roiRect.y
                val len=hypot(x2-x1,y2-y1); if(len<minLength) continue
                val vx=x2-x1; val vy=y2-y1; val den=vx*vx+vy*vy
                val t=if(den==0.0) 0.0 else (((px-x1)*vx+(py-y1)*vy)/den).coerceIn(0.0,1.0)
                val dist=hypot(px-(x1+t*vx),py-(y1+t*vy))
                if(dist>max(45.0*bitmap.width/820.0,45.0*bitmap.height/1080.0)) continue
                val d1=hypot(x1-px,y1-py); val d2=hypot(x2-px,y2-py)
                val tx=if(d1>d2)x1 else x2; val ty=if(d1>d2)y1 else y2
                val angle=Math.toDegrees(atan2(py-ty,tx-px))
                if(angle !in -5.0..95.0) continue
                val score=len-dist*2.0
                if(score>best) { best=score; bestX=tx; bestY=ty; bestAngle=angle; bestLength=len; bestDistance=dist }
            }
            if(best<0) { consecutiveValid=0; smoothedAngle=null; return HoseResult(false,px.toFloat(),py.toFloat(),0f,0f,0f,0f) }
            val old=smoothedAngle
            if(old!=null && abs(bestAngle-old)>28.0) { consecutiveValid=0; smoothedAngle=null; return HoseResult(false,px.toFloat(),py.toFloat(),0f,0f,0f,0f) }
            consecutiveValid++
            val filtered=if(old==null) bestAngle else old*.68+bestAngle*.32
            smoothedAngle=filtered
            val lengthScore=(bestLength/(bitmap.width*.38)).coerceIn(0.0,1.0)
            val proximityScore=(1.0-bestDistance/(bitmap.width*.12)).coerceIn(0.0,1.0)
            val temporalScore=(consecutiveValid/4.0).coerceIn(0.0,1.0)
            val quality=(lengthScore*.48+proximityScore*.32+temporalScore*.20).toFloat()
            return HoseResult(consecutiveValid>=2,px.toFloat(),py.toFloat(),bestX.toFloat(),bestY.toFloat(),filtered.toFloat(),quality)
        } catch(_:Throwable) {
            consecutiveValid=0; smoothedAngle=null
            return HoseResult(false,0f,0f,0f,0f,0f,0f)
        } finally { rgba.release(); rgb.release(); hsv.release(); mask.release(); clean.release(); lines.release(); kernel.release() }
    }
}

object AlignmentEngine {
    private var filteredAngle: Float? = null
    private var stableCount = 0
    @Synchronized fun reset() { filteredAngle = null; stableCount = 0 }
    fun evaluate(hose:HoseResult,targetX:Int,targetY:Int,frameWidth:Int,frameHeight:Int,tolerance:Float=5f):AlignmentResult {
        if(!hose.detected||hose.quality<.30f) { reset(); return AlignmentResult(0f,0f,false,"HOSE NOT DETECTED / LOW CONFIDENCE") }
        if(targetX<0||targetY<0||targetX>=frameWidth||targetY>=frameHeight) { reset(); return AlignmentResult(0f,0f,false,"TARGET NOT FOUND / OUT OF FRAME") }
        val targetAngle=Math.toDegrees(atan2((hose.pivotY-targetY).toDouble(),(targetX-hose.pivotX).toDouble())).toFloat()
        var error=targetAngle-hose.angle
        while(error>180f) error-=360f; while(error< -180f) error+=360f
        val distance=hypot(targetX-hose.pivotX,targetY-hose.pivotY)
        val aligned=abs(error)<=tolerance&&distance>frameWidth*.12&&targetX>hose.pivotX
        val prior = filteredAngle
        val filtered = if (prior == null) targetAngle else prior + normalizeAngle(targetAngle-prior) * .35f
        filteredAngle = filtered
        stableCount = if (aligned && (prior == null || abs(normalizeAngle(targetAngle-prior)) <= 3f)) stableCount + 1 else if (aligned) 1 else 0
        val stable = aligned && stableCount >= 3
        return AlignmentResult(filtered,error,stable,if(stable)"ALIGNED / STABLE" else if(aligned)"ALIGNMENT SETTLING" else "NOT ALIGNED")
    }
    private fun normalizeAngle(value: Float): Float { var v=value; while(v>180f)v-=360f; while(v< -180f)v+=360f; return v }
}
