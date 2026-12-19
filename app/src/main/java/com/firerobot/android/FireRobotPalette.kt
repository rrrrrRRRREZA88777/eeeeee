package com.firerobot.android

import org.opencv.core.Scalar

/** Sampled HSV profiles converted to OpenCV scale (H 0..179, S/V 0..255). */
object FireRobotPalette {
    fun hsv(h0: Double,h1: Double,s0: Double,s1: Double,v0: Double,v1: Double) = Pair(Scalar(h0*.5,s0*2.55,v0*2.55),Scalar(h1*.5,s1*2.55,v1*2.55))
    val fire = hsv(6.0,16.0,70.0,100.0,70.0,100.0)
    val orangeCat = hsv(24.0,34.0,65.0,100.0,55.0,100.0)
    val grayCat = hsv(0.0,360.0,0.0,23.0,35.0,82.0)
    val warningYellow = hsv(43.0,55.0,75.0,100.0,75.0,100.0)
    val hoseBody = hsv(0.0,360.0,0.0,15.0,25.0,39.0)
    val hoseTip = hsv(0.0,360.0,0.0,10.0,41.0,53.0)
    val hoseGrooves = hsv(0.0,360.0,0.0,15.0,18.0,25.0)
}
