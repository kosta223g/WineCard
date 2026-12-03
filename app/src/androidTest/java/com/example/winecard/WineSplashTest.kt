package com.example.winecard

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WineSplashTest {
    @Test fun bottleCracksThenWineCoversAndRevealsEntireWindow() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            for ((width, height) in listOf(360 to 800, 800 to 360)) {
                val intro = WineSplashView(instrumentation.targetContext, width / 2f, height / 2f, 240f)
                intro.layout(0, 0, width, height)
                fun frame(ms: Int) = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                    intro.drawFrame(Canvas(it), ms.toFloat())
                }
                val intact = frame(0)
                assertFalse(intact.sameAs(frame(950)))
                val cracked = frame(1400)
                val fragments = frame(1950)
                assertFalse(cracked.sameAs(fragments))
                val centerX = width / 2
                val impactY = height / 2 + 24
                val background = intact.getPixel(0, 0)
                assertEquals(background, fragments.getPixel(centerX, impactY))
                val pouring = frame(2450)
                assertFalse(background == pouring.getPixel(centerX, impactY))
                assertEquals(background, pouring.getPixel(0, 0))
                val covered = frame(3050)
                assertTrue(covered.sameAs(frame(3250)))
                val draining = frame(4625)
                val finished = frame(6000)
                for (x in listOf(0, width / 2, width - 1)) {
                    for (y in listOf(0, height / 2, height - 1)) {
                        assertEquals(255, Color.alpha(covered.getPixel(x, y)))
                        assertEquals(0, Color.alpha(finished.getPixel(x, y)))
                    }
                    assertEquals(0, Color.alpha(draining.getPixel(x, 0)))
                    assertEquals(255, Color.alpha(draining.getPixel(x, height - 1)))
                }
                assertFalse(frame(5750).sameAs(finished))
                assertTrue(finished.sameAs(Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)))
            }
        }
    }
}
