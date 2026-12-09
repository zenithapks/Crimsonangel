package com.crimsonangel.ui.theme

import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidAndAppleHazeTokensTest {

    @Test
    fun `liquid glass presets scale cleanly from floating chrome to compact pill`() {
        val chrome = CrimsonAngelLiquidGlassTokens.specFor(LiquidGlassPreset.FLOATING_CHROME)
        val rail = CrimsonAngelLiquidGlassTokens.specFor(LiquidGlassPreset.RAIL)
        val pill = CrimsonAngelLiquidGlassTokens.specFor(LiquidGlassPreset.COMPACT_PILL)

        assertTrue(chrome.refractionHeight > pill.refractionHeight)
        assertTrue(chrome.refractionAmount > pill.refractionAmount)
        assertTrue(rail.refractionHeight > pill.refractionHeight)
        assertEquals(22f, chrome.refractionHeight.value, 0.01f)
        assertTrue(chrome.opticalBlurRadius >= 10.dp && chrome.opticalBlurRadius > pill.opticalBlurRadius)
        assertTrue(CrimsonAngelLiquidGlassTokens.CounterLightScale > 0f)
        assertTrue(CrimsonAngelLiquidGlassTokens.AmbientPerimeterRim > 0f)
    }

    @Test
    fun `liquid glass highlight alpha respects press clamp and single overhead key light`() {
        assertTrue(CrimsonAngelLiquidGlassTokens.KeyLightDirX < 0f)
        assertTrue(CrimsonAngelLiquidGlassTokens.KeyLightDirY < 0f)
        val maxPressed = CrimsonAngelLiquidGlassTokens.highlightAlpha(isAmoled = false, pressProgress = 2f)
        assertEquals(
            CrimsonAngelLiquidGlassTokens.HighlightAlphaBaseDark + CrimsonAngelLiquidGlassTokens.HighlightAlphaPressBoost,
            maxPressed,
            0.0001f
        )
        assertTrue(maxPressed <= CrimsonAngelLiquidGlassTokens.HighlightAlphaMax)
        assertTrue(
            CrimsonAngelLiquidGlassTokens.highlightAlpha(isAmoled = true, pressProgress = 0f) <
                CrimsonAngelLiquidGlassTokens.highlightAlpha(isAmoled = false, pressProgress = 0f)
        )
    }

    @Test
    fun `apple dark haze tints pair overlay vibrancy lift with monotonic thickness alpha`() {
        val darkTiers = listOf(
            CrimsonAngelGlassTokens.AppleHazeMaterial.ULTRA_THIN,
            CrimsonAngelGlassTokens.AppleHazeMaterial.THIN,
            CrimsonAngelGlassTokens.AppleHazeMaterial.REGULAR,
            CrimsonAngelGlassTokens.AppleHazeMaterial.THICK
        ).map { CrimsonAngelGlassTokens.appleDarkTints(it, isAmoled = false) }

        darkTiers.forEach { tints ->
            assertEquals(2, tints.size)
            assertEquals(BlendMode.Overlay, tints[0].blendMode)
            assertTrue("Overlay tint must stay partial-alpha so dark backdrop hues remain vibrant", tints[0].color.alpha in 0.15f..0.40f)
            assertEquals(BlendMode.SrcOver, tints[1].blendMode)
        }
        assertTrue(CrimsonAngelGlassTokens.AppleFrostBlurRadius >= 32.dp)

        val alphas = darkTiers.map { it[1].color.alpha }
        for (i in 0 until alphas.lastIndex) {
            assertTrue("Expected fill alpha to increase with thickness", alphas[i] < alphas[i + 1])
        }

        val amoledThin = CrimsonAngelGlassTokens.appleDarkTints(
            CrimsonAngelGlassTokens.AppleHazeMaterial.THIN,
            isAmoled = true
        )
        assertEquals(amoledThin, GlassDefaults.appleNavbarTints(isAmoled = true))
    }

    @Test
    fun `navbar show hide and liquid slide springs preserve physics ordering`() {
        assertTrue(CrimsonAngelMotionTokens.SpringNavbarExit.dampingRatio >= 0.9f)
        assertTrue(CrimsonAngelMotionTokens.SpringNavbarEnter.stiffness > CrimsonAngelMotionTokens.SpringNavbarExit.stiffness)
        assertTrue(CrimsonAngelMotionTokens.SpringNavbarLiquidSlide.stiffness < CrimsonAngelMotionTokens.SpringSpatial.stiffness)
        assertEquals(Color(0xFF0F1219), CrimsonAngelGlassTokens.BaseDark)
    }

    @Test
    fun `dedicated header liquid and haze tokens stay separate with greyish tint and bottom focus`() {
        val headerSpec = CrimsonAngelLiquidGlassTokens.specFor(LiquidGlassPreset.HEADER_BAR)
        assertTrue(headerSpec.refractionHeight >= 18.dp)
        assertTrue(headerSpec.refractionAmount >= 20.dp)
        assertEquals(0f, headerSpec.pressRefractionBoost.value, 0.01f)
        assertTrue(CrimsonAngelHeaderHazeTokens.BlurRadius == CrimsonAngelGlassTokens.AppleFrostBlurRadius)
        assertTrue(CrimsonAngelHeaderLiquidTokens.RimColor != Color.White)
        assertTrue(CrimsonAngelHeaderHazeTokens.BottomGlowColor != Color.White)
        assertEquals(2, CrimsonAngelHeaderHazeTokens.tints(isAmoled = false).size)
        assertTrue(CrimsonAngelMotionTokens.LiquidButtonSwellScaleCircle > CrimsonAngelMotionTokens.LiquidButtonSwellScalePill)
        assertTrue(CrimsonAngelMotionTokens.LiquidButtonSwellScalePill >= 1.06f)
        assertTrue(CrimsonAngelMotionTokens.SpringLiquidButtonRelease.dampingRatio < CrimsonAngelMotionTokens.SpringLiquidButtonPress.dampingRatio)
        assertTrue(CrimsonAngelMotionTokens.SpringLiquidIllumination.stiffness >= 1000f)
        assertTrue(CrimsonAngelMotionTokens.SpringLiquidIllumination.dampingRatio >= 0.9f)
        assertTrue(CrimsonAngelMotionTokens.SpringLiquidGlowDecay.stiffness < CrimsonAngelMotionTokens.SpringLiquidIllumination.stiffness)
        assertEquals(2, CrimsonAngelHeaderHazeTokens.progressiveTints(isAmoled = false).size)
    }

    @Test
    fun `canonical header design tokens define frosted and liquid geometry and appear disappear motion`() {
        assertEquals(56.dp, CrimsonAngelHeaderTokens.BarHeightRegular)
        assertEquals(48.dp, CrimsonAngelHeaderTokens.BarHeightCompact)
        assertEquals(48.dp, CrimsonAngelHeaderTokens.barHeight(isCompactHeight = true))
        assertEquals(56.dp, CrimsonAngelHeaderTokens.barHeight(isCompactHeight = false))
        assertEquals(140.dp, CrimsonAngelHeaderTokens.ScrollTransitionDistance)

        // Smootherstep curve endpoints & monotonic transition
        assertEquals(0f, CrimsonAngelHeaderTokens.smootherStep(-0.2f), 0.0001f)
        assertEquals(0.5f, CrimsonAngelHeaderTokens.smootherStep(0.5f), 0.0001f)
        assertEquals(1f, CrimsonAngelHeaderTokens.smootherStep(1.4f), 0.0001f)
        assertTrue(CrimsonAngelHeaderTokens.smootherStep(0.25f) < CrimsonAngelHeaderTokens.smootherStep(0.75f))

        // Frosted vs Liquid header appearance/disappear physics remain cleanly calibrated
        val frostedMotion = CrimsonAngelHeaderHazeTokens.Motion
        val liquidMotion = CrimsonAngelHeaderLiquidTokens.Motion
        assertEquals(CrimsonAngelHeaderTokens.FrostedMotion, frostedMotion)
        assertEquals(CrimsonAngelHeaderTokens.LiquidMotion, liquidMotion)
        assertTrue(liquidMotion.enterSpec.dampingRatio < frostedMotion.enterSpec.dampingRatio)
        assertTrue(frostedMotion.exitSpec.dampingRatio >= 0.9f)
        assertTrue(liquidMotion.exitSpec.dampingRatio >= 0.9f)
        assertTrue(
            kotlin.math.abs(liquidMotion.enterTranslationDp.value) >
                kotlin.math.abs(frostedMotion.enterTranslationDp.value)
        )
        assertTrue(liquidMotion.minScaleY < frostedMotion.minScaleY)
        assertTrue(liquidMotion.scrollRevealParallaxDp > frostedMotion.scrollRevealParallaxDp)

        // ReduceMotion keeps toggle opacity strictly linear 0..1 while standard Liquid applies delayed clear reveal
        assertEquals(0.05f, CrimsonAngelHeaderTokens.computeToggleAlpha(0.05f, com.crimsonangel.data.preferences.GlassStyle.LIQUID, reduceMotion = true), 0.0001f)
        assertEquals(0f, CrimsonAngelHeaderTokens.computeToggleAlpha(0.05f, com.crimsonangel.data.preferences.GlassStyle.LIQUID, reduceMotion = false), 0.0001f)
        assertTrue(
            CrimsonAngelHeaderTokens.computeToggleAlpha(0.5f, com.crimsonangel.data.preferences.GlassStyle.FROSTED, reduceMotion = false) >
                CrimsonAngelHeaderTokens.computeToggleAlpha(0.5f, com.crimsonangel.data.preferences.GlassStyle.LIQUID, reduceMotion = false)
        )
    }

    @Test
    fun `navbar tab transitions define 12 distinct directional specs across all ordered pairs`() {
        val pairs = buildList {
            for (from in NavbarTabId.entries) {
                for (to in NavbarTabId.entries) {
                    if (from != to) add(from to to)
                }
            }
        }
        assertEquals(12, pairs.size)

        val specs = pairs.map { (from, to) -> CrimsonAngelNavTransitions.tabTransitionFor(from, to) }
        assertEquals("All 12 directed navbar tab pairs should have unique transition specs", 12, specs.toSet().size)

        pairs.forEach { (from, to) ->
            val spec = CrimsonAngelNavTransitions.tabTransitionFor(from, to)
            if (to.index > from.index) {
                assertTrue("Forward hop $from->$to enterX must be positive", spec.enterOffsetXFraction > 0f)
                assertTrue("Forward hop $from->$to exitX must be negative", spec.exitOffsetXFraction < 0f)
            } else {
                assertTrue("Backward hop $from->$to enterX must be negative", spec.enterOffsetXFraction < 0f)
                assertTrue("Backward hop $from->$to exitX must be positive", spec.exitOffsetXFraction > 0f)
            }
            assertTrue(spec.enterInitialScale in 0.90f..0.995f)
            assertTrue(spec.exitTargetScale in 0.90f..0.995f)
            assertTrue(spec.enterDampingRatio in 0.72f..0.95f)
            assertTrue(spec.exitDampingRatio in 0.76f..0.95f)
            assertTrue(spec.enterFadeDurationMs > spec.exitFadeDurationMs)
        }

        // Horizon span (Home <-> Profile) sweeps wider laterally than adjacent Home <-> Search
        val horizon = CrimsonAngelNavTransitions.tabTransitionFor(NavbarTabId.HOME, NavbarTabId.PROFILE)
        val adjacent = CrimsonAngelNavTransitions.tabTransitionFor(NavbarTabId.HOME, NavbarTabId.SEARCH)
        assertTrue(horizon.enterOffsetXFraction > adjacent.enterOffsetXFraction)
    }

    @Test
    fun `settings root and subpages use matched lateral push and pop transitions`() {
        assertTrue(CrimsonAngelNavTransitions.isLateralChildRoute("settings/playback"))
        assertTrue(CrimsonAngelNavTransitions.isLateralChildRoute("settings/gifts"))
        assertFalse(CrimsonAngelNavTransitions.isLateralChildRoute("profile"))

        val pushExit = CrimsonAngelNavTransitions.tabExit("profile", "settings/appearance", reduceMotion = false)
        assertEquals(CrimsonAngelNavTransitions.lateralPushExit(false).toString(), pushExit.toString())
        assertNotEquals(CrimsonAngelNavTransitions.fadeThroughExit(false).toString(), pushExit.toString())

        val popEnter = CrimsonAngelNavTransitions.tabEnter("settings/appearance", "profile", reduceMotion = false)
        assertEquals(CrimsonAngelNavTransitions.lateralPopEnter(false).toString(), popEnter.toString())
        assertNotEquals(CrimsonAngelNavTransitions.fadeThroughEnter(false).toString(), popEnter.toString())

        assertEquals(fadeOut(snap()), CrimsonAngelNavTransitions.tabExit("profile", "settings/appearance", reduceMotion = true))
        assertEquals(fadeIn(snap()), CrimsonAngelNavTransitions.tabEnter("settings/appearance", "profile", reduceMotion = true))
    }

    @Test
    fun `navbar route mapping and reduce motion tab enter exit resolution behave deterministically`() {
        assertEquals(NavbarTabId.HOME, navbarTabIdForRoute("home"))
        assertEquals(NavbarTabId.SEARCH, navbarTabIdForRoute("search"))
        assertEquals(NavbarTabId.LIBRARY, navbarTabIdForRoute("library"))
        assertEquals(NavbarTabId.LIBRARY, navbarTabIdForRoute("library?filter=watchlist"))
        assertEquals(NavbarTabId.PROFILE, navbarTabIdForRoute("profile"))
        assertEquals(NavbarTabId.PROFILE, navbarTabIdForRoute("settings"))
        assertNull(navbarTabIdForRoute("details/123"))
        assertNull(navbarTabIdForRoute(null))

        val routes = listOf("home", "search", "library?filter=watchlist", "profile")
        for (fromRoute in routes) {
            for (toRoute in routes) {
                if (fromRoute == toRoute) continue
                val reducedEnter = CrimsonAngelNavTransitions.tabEnter(
                    fromRoute = fromRoute,
                    toRoute = toRoute,
                    reduceMotion = true,
                    isLiquidGlass = true,
                    isRtl = true
                )
                val reducedExit = CrimsonAngelNavTransitions.tabExit(
                    fromRoute = fromRoute,
                    toRoute = toRoute,
                    reduceMotion = true,
                    isLiquidGlass = true,
                    isRtl = true
                )
                assertEquals(fadeIn(snap()), reducedEnter)
                assertEquals(fadeOut(snap()), reducedExit)

                val fullEnter = CrimsonAngelNavTransitions.tabEnter(
                    fromRoute = fromRoute,
                    toRoute = toRoute,
                    reduceMotion = false,
                    isLiquidGlass = true,
                    isRtl = false
                )
                assertNotEquals(reducedEnter, fullEnter)
            }
        }
    }

    @Test
    fun `tilted light direction preserves unit length and clamps extreme angles`() {
        val rest = CrimsonAngelLiquidGlassTokens.computeTiltedLightDirection(0f, 0f)
        val baseLen = kotlin.math.hypot(CrimsonAngelLiquidGlassTokens.KeyLightDirX, CrimsonAngelLiquidGlassTokens.KeyLightDirY)
        assertEquals(CrimsonAngelLiquidGlassTokens.KeyLightDirX / baseLen, rest.x, 0.0005f)
        assertEquals(CrimsonAngelLiquidGlassTokens.KeyLightDirY / baseLen, rest.y, 0.0005f)

        val extremePos = CrimsonAngelLiquidGlassTokens.computeTiltedLightDirection(5f, 5f)
        val clampedPos = CrimsonAngelLiquidGlassTokens.computeTiltedLightDirection(1.0f, 1.0f)
        assertEquals(clampedPos.x, extremePos.x, 0.0001f)
        assertEquals(clampedPos.y, extremePos.y, 0.0001f)
        assertEquals(1f, kotlin.math.hypot(extremePos.x, extremePos.y), 0.0005f)

        val extremeNeg = CrimsonAngelLiquidGlassTokens.computeTiltedLightDirection(-5f, -5f)
        assertEquals(1f, kotlin.math.hypot(extremeNeg.x, extremeNeg.y), 0.0005f)
        assertNotEquals(extremePos.x, extremeNeg.x)

        val chrome = CrimsonAngelLiquidGlassTokens.specFor(LiquidGlassPreset.FLOATING_CHROME)
        val pill = CrimsonAngelLiquidGlassTokens.specFor(LiquidGlassPreset.COMPACT_PILL)
        assertTrue(chrome.dispersion > pill.dispersion)
        assertTrue(chrome.pressRefractionBoost > pill.pressRefractionBoost)
    }

    @Test
    fun `backdrop source registry promotes latest source and falls back cleanly on detach`() {
        val registry = BackdropSourceRegistry<String>()
        assertNull(registry.activeSource)

        assertTrue(registry.register("home"))
        assertEquals("home", registry.activeSource)
        assertTrue(registry.isActive("home"))

        assertTrue(registry.register("navHost"))
        assertEquals("navHost", registry.activeSource)
        assertTrue(registry.isActive("navHost"))
        assertEquals(2, registry.size())

        // Unregistering inactive Home source leaves NavHost active
        assertEquals(false, registry.unregister("home"))
        assertEquals("navHost", registry.activeSource)

        // Switching back to Home and then detaching NavHost promotes Home back cleanly
        assertTrue(registry.register("home"))
        assertEquals(false, registry.unregister("navHost"))
        assertEquals("home", registry.activeSource)

        assertTrue(registry.unregister("home"))
        assertNull(registry.activeSource)
    }

    @Test
    fun `dialog liquid glass tokens remain visibly clearer and glossier than frosted glass`() {
        assertTrue(CrimsonAngelLiquidGlassTokens.DialogCrystalBlurRadius in 14.dp..20.dp)
        assertTrue(CrimsonAngelLiquidGlassTokens.DialogCrystalBlurRadius > CrimsonAngelLiquidGlassTokens.OverlayCrystalBlurRadius)
        assertTrue(CrimsonAngelLiquidGlassTokens.DialogCrystalBlurRadius < CrimsonAngelGlassTokens.AppleFrostBlurRadius)
        assertEquals(0f, CrimsonAngelLiquidGlassTokens.DialogCrystalNoiseFactor, 0.0001f)
        assertTrue(CrimsonAngelLiquidGlassTokens.DialogRimTopLeftDark > 0.55f)
        assertTrue(CrimsonAngelLiquidGlassTokens.DialogScrimAlpha < CrimsonAngelGlassTokens.ScrimAlpha)
        assertTrue(CrimsonAngelLiquidGlassTokens.DialogWindowFillDarkAlpha < 0.55f)

        val darkDialogTints = CrimsonAngelLiquidGlassTokens.dialogHazeTints(isAmoled = false)
        val amoledDialogTints = CrimsonAngelLiquidGlassTokens.dialogHazeTints(isAmoled = true)
        val frostedRegularTints = CrimsonAngelGlassTokens.appleDarkTints(
            material = CrimsonAngelGlassTokens.AppleHazeMaterial.REGULAR,
            isAmoled = false
        )
        assertEquals(2, darkDialogTints.size)
        assertEquals(BlendMode.Overlay, darkDialogTints[0].blendMode)
        assertTrue(amoledDialogTints[1].color.alpha > darkDialogTints[1].color.alpha)
        assertTrue(darkDialogTints[1].color.alpha < frostedRegularTints[1].color.alpha)
        assertTrue(
            resolveWindowBlurRadiusPx(enabled = true, dismissing = false, requestedBlurPx = 76, isLiquidGlass = true) <
                resolveWindowBlurRadiusPx(enabled = true, dismissing = false, requestedBlurPx = 76, isLiquidGlass = false)
        )
        assertEquals(
            0,
            resolveWindowBlurRadiusPx(enabled = true, dismissing = true, requestedBlurPx = 76, isLiquidGlass = true)
        )
    }

    @Test
    fun `liquid glass v2_5 prismatic caustic and ripple constants stay within subtle bounds`() {
        assertTrue(CrimsonAngelLiquidGlassTokens.PrismaticCausticChrome in 0.08f..0.30f)
        assertTrue(CrimsonAngelLiquidGlassTokens.PrismaticCausticPill <= CrimsonAngelLiquidGlassTokens.PrismaticCausticChrome)
        assertTrue(CrimsonAngelLiquidGlassTokens.TapRippleDurationMs in 200..450)
    }

    @Test
    fun `liquid droplet physics applies hyperbolic rubber band and volume preserving anisotropic stretch`() {
        // Hyperbolic rubber-banding stays strictly bounded by maxPull and preserves sign
        assertEquals(0f, LiquidDropletPhysics.rubberBand(0f, 30f), 0.0001f)
        assertTrue(LiquidDropletPhysics.rubberBand(10f, 30f) > 0f)
        assertTrue(LiquidDropletPhysics.rubberBand(200f, 30f) < 30f)
        assertTrue(LiquidDropletPhysics.rubberBand(-200f, 30f) > -30f)

        // Pulling horizontally stretches scaleX and thins scaleY (volume conservation), translates right, tips +Y, anchors trailing left
        val pullRight = LiquidDropletPhysics.computeTransform(
            pressProgress = 1f,
            pullNormalized = androidx.compose.ui.geometry.Offset(0.85f, 0f),
            touchNormalized = androidx.compose.ui.geometry.Offset(0.5f, 0.5f),
            baseSwell = CrimsonAngelMotionTokens.LiquidButtonSwellScalePill,
            maxTranslatePx = 24f
        )
        assertTrue("Horizontal pull should elongate X more than Y", pullRight.scaleX > pullRight.scaleY)
        assertTrue("Horizontal pull should thin Y slightly below isotropic swell", pullRight.scaleY < CrimsonAngelMotionTokens.LiquidButtonSwellScalePill)
        assertTrue("Pulling right should translate positively along X", pullRight.translationX > 15f)
        assertTrue("Pulling right should tilt +rotationY", pullRight.rotationY > 0f)
        assertTrue("Trailing-edge surface tension should anchor pivot left of center", pullRight.pivotX < 0.5f)

        // Pulling vertically stretches scaleY and thins scaleX
        val pullDown = LiquidDropletPhysics.computeTransform(
            pressProgress = 1f,
            pullNormalized = androidx.compose.ui.geometry.Offset(0f, 0.85f),
            touchNormalized = androidx.compose.ui.geometry.Offset(0.5f, 0.5f),
            baseSwell = CrimsonAngelMotionTokens.LiquidButtonSwellScalePill,
            maxTranslatePx = 24f
        )
        assertTrue("Vertical pull should elongate Y more than X", pullDown.scaleY > pullDown.scaleX)
        assertTrue("Pulling down should translate positively along Y", pullDown.translationY > 15f)
        assertTrue("Pulling down should tilt -rotationX", pullDown.rotationX < 0f)

        // Coupled recoil springs stay underdamped for elastic release while drag-follow stays crisp
        assertTrue(CrimsonAngelMotionTokens.SpringLiquidElasticRecoil.dampingRatio < 0.55f)
        assertTrue(CrimsonAngelMotionTokens.SpringLiquidDragFollow.stiffness > CrimsonAngelMotionTokens.SpringLiquidElasticRecoil.stiffness)
    }
}
