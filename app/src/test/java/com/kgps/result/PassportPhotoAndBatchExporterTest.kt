package com.kgps.result

import com.kgps.result.photo.BatchPhotoExporter
import com.kgps.result.photo.FloatBox
import com.kgps.result.photo.PassportBgColor
import com.kgps.result.photo.PassportCustomBgStore
import com.kgps.result.photo.PassportEditSettings
import com.kgps.result.photo.PassportPhotoEngine
import com.kgps.result.photo.PhotoNamePattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PassportPhotoAndBatchExporterTest {

    @Test
    fun buildFileNameSupportsBanglaAndEnglishPatterns() {
        val bnFull = BatchPhotoExporter.buildFileName(
            yearLabel = "২০২৬",
            classLabel = "পঞ্চম",
            roll = 1,
            name = "রাফি হাসান",
            pattern = PhotoNamePattern.YEAR_CLASS_ROLL_NAME,
            useBanglaDigits = true
        )
        assertEquals("২০২৬_পঞ্চম_০১_রাফি_হাসান.jpg", bnFull)

        val enFull = BatchPhotoExporter.buildFileName(
            yearLabel = "২০২৬",
            classLabel = "Class5",
            roll = 7,
            name = "Rafi/Hasan",
            pattern = PhotoNamePattern.YEAR_CLASS_ROLL_NAME,
            useBanglaDigits = false
        )
        assertEquals("2026_Class5_07_RafiHasan.jpg", enFull)

        val rollName = BatchPhotoExporter.buildFileName(
            yearLabel = "2026",
            classLabel = "পঞ্চম",
            roll = 12,
            name = "মীম",
            pattern = PhotoNamePattern.ROLL_NAME,
            useBanglaDigits = true
        )
        assertEquals("১২_মীম.jpg", rollName)
    }

    @Test
    fun ensureUniqueEntryNameAppendsSuffixOnCollisions() {
        val used = mutableSetOf<String>()
        val first = BatchPhotoExporter.ensureUniqueEntryName("2026/পঞ্চম/০১_রাফি.jpg", used)
        val second = BatchPhotoExporter.ensureUniqueEntryName("2026/পঞ্চম/০১_রাফি.jpg", used)
        val third = BatchPhotoExporter.ensureUniqueEntryName("2026/পঞ্চম/০১_রাফি.jpg", used)

        assertEquals("2026/পঞ্চম/০১_রাফি.jpg", first)
        assertEquals("2026/পঞ্চম/০১_রাফি_2.jpg", second)
        assertEquals("2026/পঞ্চম/০১_রাফি_3.jpg", third)
        assertTrue(used.size == 3)
    }

    @Test
    fun combineHeadAndNeckRollDegBlendsAndClampsProperly() {
        val aligned = PassportPhotoEngine.combineHeadAndNeckRollDeg(
            eyeRollDeg = 6f,
            jawRollDeg = 6f,
            shoulderRollDeg = 4f,
            neckLeanDeg = 0f
        )
        assertTrue("Expected blended angle between 4 and 6, got $aligned", aligned in 4.5f..6.0f)

        val opposite = PassportPhotoEngine.combineHeadAndNeckRollDeg(
            eyeRollDeg = 8f,
            jawRollDeg = 8f,
            shoulderRollDeg = -4f,
            neckLeanDeg = 0f
        )
        assertTrue("Expected balanced angle closer to eyes, got $opposite", opposite in 3.5f..6.5f)

        val clamped = PassportPhotoEngine.combineHeadAndNeckRollDeg(
            eyeRollDeg = 35f,
            jawRollDeg = 30f,
            shoulderRollDeg = 28f,
            neckLeanDeg = 10f
        )
        assertEquals(22f, clamped, 0.01f)
    }

    @Test
    fun resolveStableFaceRollDegAppliesDeadZoneAndIgnoresDisagreeingAngles() {
        // Near-level photos stay completely straight (0°)
        assertEquals(0f, PassportPhotoEngine.resolveStableFaceRollDeg(eyeRollDeg = 1.2f, headEulerRollDeg = 1.0f, jawRollDeg = 1.1f), 0.001f)
        assertEquals(0f, PassportPhotoEngine.resolveStableFaceRollDeg(eyeRollDeg = -1.5f, headEulerRollDeg = -1.0f, jawRollDeg = -1.4f), 0.001f)

        // Agreeing signals blend smoothly
        val blended = PassportPhotoEngine.resolveStableFaceRollDeg(
            eyeRollDeg = 6f,
            headEulerRollDeg = 5f,
            jawRollDeg = 5.5f
        )
        assertTrue("Expected blended roll around 5.6°, got $blended", blended in 5.2f..5.9f)

        // Strongly disagreeing Euler Z and jaw roll are ignored in favor of eye line
        val ignoresNoise = PassportPhotoEngine.resolveStableFaceRollDeg(
            eyeRollDeg = 4f,
            headEulerRollDeg = -10f,
            jawRollDeg = 14f
        )
        assertEquals(4f, ignoresNoise, 0.01f)

        // Clamps extreme angles cleanly to ±18°
        assertEquals(18f, PassportPhotoEngine.resolveStableFaceRollDeg(eyeRollDeg = 28f, headEulerRollDeg = 25f), 0.01f)
        assertEquals(-18f, PassportPhotoEngine.resolveStableFaceRollDeg(eyeRollDeg = -28f, headEulerRollDeg = -25f), 0.01f)
    }

    @Test
    fun computeAutoPassportCropBoundsStaysInsideRotatedAndSwappedBounds() {
        val face = FloatBox(left = 200f, top = 160f, right = 400f, bottom = 380f)
        val rotated = PassportPhotoEngine.computeAutoPassportCropBounds(
            imageW = 600f,
            imageH = 800f,
            rotatedFace = face,
            autoCrop = true,
            keepInsideBounds = true,
            rotationDeg = 5f
        )
        assertTrue("left ${rotated.left} < 0", rotated.left >= 0f)
        assertTrue("top ${rotated.top} < 0", rotated.top >= 0f)
        assertTrue("right ${rotated.right} > 600", rotated.right <= 600f)
        assertTrue("bottom ${rotated.bottom} > 800", rotated.bottom <= 800f)
        assertEquals(PassportPhotoEngine.PASSPORT_ASPECT, rotated.width / rotated.height, 0.01f)

        // 90°-swapped landscape dimensions keep crop strictly inside bounds
        val swappedFace = FloatBox(left = 300f, top = 120f, right = 500f, bottom = 360f)
        val swapped = PassportPhotoEngine.computeAutoPassportCropBounds(
            imageW = 800f,
            imageH = 600f,
            rotatedFace = swappedFace,
            autoCrop = true,
            keepInsideBounds = true,
            rotationDeg = 0f
        )
        assertTrue("left ${swapped.left} < 0", swapped.left >= 0f)
        assertTrue("top ${swapped.top} < 0", swapped.top >= 0f)
        assertTrue("right ${swapped.right} > 800", swapped.right <= 800f)
        assertTrue("bottom ${swapped.bottom} > 600", swapped.bottom <= 600f)
        assertEquals(PassportPhotoEngine.PASSPORT_ASPECT, swapped.width / swapped.height, 0.01f)
    }

    @Test
    fun isMaskUsableAndFallbackPortraitMaskSeparateWallFromSubjectWithoutWhiteOval() {
        val w = 80
        val h = 100
        // Slightly generous ML Kit face box like the real student portrait screenshot
        val face = FloatBox(left = 24f, top = 22f, right = 56f, bottom = 58f)

        // Degenerate masks rejected
        assertFalse(PassportPhotoEngine.isMaskUsableBounds(FloatArray(w * h) { 0f }, w, h, face))
        assertFalse(PassportPhotoEngine.isMaskUsableBounds(FloatArray(w * h) { 1f }, w, h, face))

        // Face-erased mask rejected even though overall foreground ratio looks plausible
        val faceErased = FloatArray(w * h) { idx ->
            val y = idx / w
            if (y > 60) 1f else 0f
        }
        assertFalse(PassportPhotoEngine.isMaskUsableBounds(faceErased, w, h, face))

        // Synthetic white wall with warm skin head, narrower neck, and dark purple shoulders
        val wallColor = (0xFF shl 24) or (246 shl 16) or (246 shl 8) or 246
        val skinColor = (0xFF shl 24) or (210 shl 16) or (165 shl 8) or 132
        val hairColor = (0xFF shl 24) or (30 shl 16) or (28 shl 8) or 32
        val uniformColor = (0xFF shl 24) or (112 shl 16) or (46 shl 8) or 98
        val pixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            when {
                x in 34..46 && y in 52..64 -> skinColor // neck
                x in 30..50 && y in 26..52 -> skinColor // face narrower than face box
                x in 28..52 && y in 18..36 -> hairColor // hair crown
                x in 10..70 && y in 64 until h -> uniformColor // shoulders/uniform
                else -> wallColor
            }
        }

        val fallback = PassportPhotoEngine.computeFallbackPortraitMaskForBounds(pixels, w, h, face)
        assertNotNull("Expected valid fallback portrait mask", fallback)
        val mask = fallback!!
        assertTrue(PassportPhotoEngine.isMaskUsableBounds(mask, w, h, face))

        // Corners should be background (<= 0.1f)
        assertTrue("Top-left corner mask=${mask[0]}", mask[0] <= 0.1f)
        assertTrue("Top-right corner mask=${mask[w - 1]}", mask[w - 1] <= 0.1f)
        // White wall right beside the face & neck (inside old giant oval!) MUST be removed (<= 0.1f)
        val besideCheekLeft = 44 * w + 24
        val besideNeckRight = 56 * w + 54
        assertTrue("Wall beside left cheek should be removed, got ${mask[besideCheekLeft]}", mask[besideCheekLeft] <= 0.1f)
        assertTrue("Wall beside right neck should be removed, got ${mask[besideNeckRight]}", mask[besideNeckRight] <= 0.1f)
        // Center of face and purple uniform should remain solid foreground (>= 0.9f)
        assertTrue("Face center mask=${mask[40 * w + 40]}", mask[40 * w + 40] >= 0.9f)
        assertTrue("Uniform center mask=${mask[80 * w + 40]}", mask[80 * w + 40] >= 0.9f)
    }

    @Test
    fun fallbackPortraitMaskErasesTwoTonePeelingWallAndStainsWhileKeepingSubject() {
        val w = 100
        val h = 120
        val face = FloatBox(left = 30f, top = 26f, right = 70f, bottom = 70f)

        val tealWall = (0xFF shl 24) or (126 shl 16) or (190 shl 8) or 186
        val whitePlaster = (0xFF shl 24) or (246 shl 16) or (248 shl 8) or 246
        val tealFlakeMix = (0xFF shl 24) or (186 shl 16) or (219 shl 8) or 216
        val stainMark = (0xFF shl 24) or (122 shl 16) or (128 shl 8) or 124
        val isolatedWallSpeck = (0xFF shl 24) or (110 shl 16) or (95 shl 8) or 80
        val skinColor = (0xFF shl 24) or (202 shl 16) or (156 shl 8) or 128
        val hairColor = (0xFF shl 24) or (34 shl 16) or (28 shl 8) or 30
        val magentaShirt = (0xFF shl 24) or (158 shl 16) or (72 shl 8) or 128

        val pixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            when {
                // Subject: hair, face, neck, magenta uniform shirt (with enclosed shaded teal loops inside shoulder straps!)
                x in 42..58 && y in 64..78 -> skinColor
                x in 35..65 && y in 30..64 -> skinColor
                x in 32..68 && y in 18..42 -> hairColor
                // Shaded pale-teal wall trapped inside left shoulder-strap loop
                x in 18..25 && y in 84..89 -> (0xFF shl 24) or (152 shl 16) or (198 shl 8) or 198
                // Darker shaded teal wall trapped inside right shoulder-strap loop
                x in 74..81 && y in 84..89 -> (0xFF shl 24) or (85 shl 16) or (140 shl 8) or 137
                // Dark greenish-teal pocket right beside the neck
                x in 60..63 && y in 68..73 -> (0xFF shl 24) or (77 shl 16) or (94 shl 8) or 88
                // Navy-blue school pocket badge on lower-right chest (must NOT be erased!)
                x in 56..64 && y in 106..113 -> (0xFF shl 24) or (114 shl 16) or (131 shl 8) or 157
                x in 12..88 && y in 78 until h -> magentaShirt
                // Upper-left weathered wooden/gray strip on teal wall
                x in 0..24 && y in 26..34 -> stainMark
                // Small detached stain floating in middle of right wall
                x in 78..83 && y in 42..47 -> isolatedWallSpeck
                // Peeling transition band and two-toned wall (teal left, white plaster right + patches)
                x >= 60 && y < 78 -> whitePlaster
                x in 56..59 && y in 0..78 -> tealFlakeMix
                x in 16..28 && y in 52..68 -> whitePlaster
                else -> tealWall
            }
        }

        val mask = PassportPhotoEngine.computeFallbackPortraitMaskForBounds(pixels, w, h, face)
        assertNotNull("Expected valid mask for two-tone peeling wall", mask)
        val m = mask!!

        // Left teal wall, right white plaster, weathered bar, isolated stain, enclosed epaulette loops, and neck pocket MUST be removed
        assertTrue("Top-left teal corner=${m[2 * w + 2]}", m[2 * w + 2] <= 0.1f)
        assertTrue("Mid-left teal wall=${m[50 * w + 10]}", m[50 * w + 10] <= 0.1f)
        assertTrue("Lower-left teal beside shoulder=${m[74 * w + 8]}", m[74 * w + 8] <= 0.1f)
        assertTrue("Upper-left weathered bar=${m[30 * w + 10]}", m[30 * w + 10] <= 0.1f)
        assertTrue("Right white plaster=${m[30 * w + 88]}", m[30 * w + 88] <= 0.1f)
        assertTrue("Floating right wall speck=${m[44 * w + 80]}", m[44 * w + 80] <= 0.1f)
        assertTrue("White patch inside left teal=${m[60 * w + 22]}", m[60 * w + 22] <= 0.1f)
        assertTrue("Left epaulette shaded teal loop=${m[86 * w + 21]}", m[86 * w + 21] <= 0.1f)
        assertTrue("Right epaulette shaded teal loop=${m[86 * w + 77]}", m[86 * w + 77] <= 0.1f)
        assertTrue("Right neck dark teal pocket=${m[70 * w + 61]}", m[70 * w + 61] <= 0.1f)

        // Hair, face, neck, and magenta uniform MUST remain solid foreground
        assertTrue("Hair crown=${m[22 * w + 50]}", m[22 * w + 50] >= 0.85f)
        assertTrue("Face center=${m[48 * w + 50]}", m[48 * w + 50] >= 0.9f)
        assertTrue("Neck=${m[70 * w + 50]}", m[70 * w + 50] >= 0.85f)
        assertTrue("Magenta shirt left=${m[96 * w + 26]}", m[96 * w + 26] >= 0.9f)
        assertTrue("Magenta shirt center=${m[96 * w + 50]}", m[96 * w + 50] >= 0.9f)
        assertTrue("Magenta shirt right=${m[96 * w + 74]}", m[96 * w + 74] >= 0.9f)
        assertTrue("Navy chest badge=${m[109 * w + 60]}", m[109 * w + 60] >= 0.9f)

        // Null faceBounds degrades gracefully on the same two-tone peeling wall
        val noFaceMask = PassportPhotoEngine.computeFallbackPortraitMaskForBounds(pixels, w, h, null)
        assertNotNull("Expected valid fallback mask even without face bounds", noFaceMask)
        assertTrue("No-face teal left=${noFaceMask!![50 * w + 10]}", noFaceMask[50 * w + 10] <= 0.15f)
        assertTrue("No-face white right=${noFaceMask[30 * w + 88]}", noFaceMask[30 * w + 88] <= 0.15f)
        assertTrue("No-face shirt center=${noFaceMask[96 * w + 50]}", noFaceMask[96 * w + 50] >= 0.9f)
    }

    @Test
    fun fallbackPortraitMaskProtectsWhiteShirtAgainstWhiteWall() {
        val w = 80
        val h = 100
        val face = FloatBox(left = 24f, top = 22f, right = 56f, bottom = 58f)
        val wallColor = (0xFF shl 24) or (244 shl 16) or (244 shl 8) or 244
        val whiteShirt = (0xFF shl 24) or (248 shl 16) or (248 shl 8) or 248
        val collarEdge = (0xFF shl 24) or (205 shl 16) or (205 shl 8) or 208
        val skinColor = (0xFF shl 24) or (210 shl 16) or (165 shl 8) or 132
        val hairColor = (0xFF shl 24) or (30 shl 16) or (28 shl 8) or 32

        val pixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            when {
                x in 34..46 && y in 52..64 -> skinColor
                x in 30..50 && y in 26..52 -> skinColor
                x in 28..52 && y in 18..36 -> hairColor
                x in 14..66 && y in 64 until h && (x <= 15 || x >= 65 || y == 64) -> collarEdge
                x in 15..65 && y in 65 until h -> whiteShirt
                else -> wallColor
            }
        }

        val mask = PassportPhotoEngine.computeFallbackPortraitMaskForBounds(pixels, w, h, face)
        assertNotNull(mask)
        val m = mask!!
        assertTrue("Top wall corner=${m[0]}", m[0] <= 0.1f)
        assertTrue("Wall beside cheek=${m[44 * w + 24]}", m[44 * w + 24] <= 0.1f)
        assertTrue("White shirt center=${m[82 * w + 40]}", m[82 * w + 40] >= 0.9f)
        assertTrue("White shirt side=${m[82 * w + 26]}", m[82 * w + 26] >= 0.85f)
    }

    @Test
    fun customBgStoreHandlesHexRoundTripHsvAndSavedPalette() {
        val sampleBlue = 0xFF1E73BE.toInt()
        assertEquals("#1E73BE", PassportCustomBgStore.formatHexColor(sampleBlue))
        assertEquals(sampleBlue, PassportCustomBgStore.parseHexColor("#1e73be"))
        assertEquals(sampleBlue, PassportCustomBgStore.parseHexColor("1E73BE"))
        assertEquals(0xFF00FFAA.toInt(), PassportCustomBgStore.parseHexColor("#0FA"))
        assertNull(PassportCustomBgStore.parseHexColor("not-a-color"))

        // HSV round-trip preserves RGB closely
        val (h, s, v) = PassportCustomBgStore.argbToHsv(sampleBlue)
        assertEquals(sampleBlue, PassportCustomBgStore.hsvToArgb(h, s, v))

        // Saved colors deduplicate newest-first, serialize/deserialize, and remove cleanly
        var list = emptyList<Int>()
        list = PassportCustomBgStore.addColor(list, 0xFF112233.toInt())
        list = PassportCustomBgStore.addColor(list, 0xFF445566.toInt())
        list = PassportCustomBgStore.addColor(list, 0xFF112233.toInt())
        assertEquals(listOf(0xFF112233.toInt(), 0xFF445566.toInt()), list)

        val serialized = PassportCustomBgStore.serializeColors(list)
        assertEquals(list, PassportCustomBgStore.deserializeColors(serialized))

        val removed = PassportCustomBgStore.removeColor(list, 0xFF112233.toInt())
        assertEquals(listOf(0xFF445566.toInt()), removed)

        // Contrast helper distinguishes light and dark colors
        assertTrue(PassportCustomBgStore.isLightColor(0xFFFFFFFF.toInt()))
        assertFalse(PassportCustomBgStore.isLightColor(0xFF1A4E8A.toInt()))

        // PassportEditSettings resolves custom and preset colors accurately
        val customSettings = PassportEditSettings(
            removeBg = true,
            bgColor = PassportBgColor.CUSTOM,
            customBgColorInt = sampleBlue
        )
        assertEquals(sampleBlue, customSettings.resolvedBgColorInt())
        assertNull(customSettings.copy(bgColor = PassportBgColor.ORIGINAL).resolvedBgColorInt())
        assertNull(customSettings.copy(removeBg = false).resolvedBgColorInt())
        assertEquals(PassportBgColor.SKY_BLUE.colorInt, customSettings.copy(bgColor = PassportBgColor.SKY_BLUE).resolvedBgColorInt())
    }

    @Test
    fun passportPhotoSizeResolvesIdsAndAspects() {
        assertEquals(com.kgps.result.photo.PassportPhotoSize.MM_35X45, com.kgps.result.photo.PassportPhotoSize.fromId("35x45"))
        assertEquals(com.kgps.result.photo.PassportPhotoSize.MM_45X55, com.kgps.result.photo.PassportPhotoSize.fromId("45x55"))
        assertEquals(com.kgps.result.photo.PassportPhotoSize.MM_35X45, com.kgps.result.photo.PassportPhotoSize.fromId("unknown"))
        assertEquals(com.kgps.result.photo.PassportPhotoSize.MM_35X45, com.kgps.result.photo.PassportPhotoSize.fromId(null))

        val s35 = com.kgps.result.photo.PassportPhotoSize.MM_35X45
        val s45 = com.kgps.result.photo.PassportPhotoSize.MM_45X55
        assertEquals(35f / 45f, s35.aspect, 0.0001f)
        assertEquals(45f / 55f, s45.aspect, 0.0001f)
        assertEquals(s35.aspect, s35.outputWidth.toFloat() / s35.outputHeight.toFloat(), 0.001f)
        assertEquals(s45.aspect, s45.outputWidth.toFloat() / s45.outputHeight.toFloat(), 0.001f)
    }

    @Test
    fun passportPhotoExporterDpiKbAndEnhancerWorkAccurately() {
        val s35 = com.kgps.result.photo.PassportPhotoSize.MM_35X45
        val s45 = com.kgps.result.photo.PassportPhotoSize.MM_45X55

        // Exact physical mm -> pixel dimensions at 150 / 300 / 600 DPI
        assertEquals(207 to 266, com.kgps.result.photo.PassportPhotoExporter.pixelDimensions(s35, com.kgps.result.photo.PassportExportDpi.DPI_150))
        assertEquals(413 to 531, com.kgps.result.photo.PassportPhotoExporter.pixelDimensions(s35, com.kgps.result.photo.PassportExportDpi.DPI_300))
        assertEquals(827 to 1063, com.kgps.result.photo.PassportPhotoExporter.pixelDimensions(s35, com.kgps.result.photo.PassportExportDpi.DPI_600))
        assertEquals(531 to 650, com.kgps.result.photo.PassportPhotoExporter.pixelDimensions(s45, com.kgps.result.photo.PassportExportDpi.DPI_300))

        // JFIF APP0 DPI injection (insertion case when no APP0 exists)
        val bareJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xDB.toByte(), 0x00, 0x04, 0x00, 0x00)
        val injected300 = com.kgps.result.photo.PassportPhotoExporter.injectJpegDpi(bareJpeg, 300)
        assertEquals(300 to 300, com.kgps.result.photo.PassportPhotoExporter.readJpegDpi(injected300))

        // JFIF APP0 DPI patching (in-place update when APP0 already exists)
        val patched600 = com.kgps.result.photo.PassportPhotoExporter.injectJpegDpi(injected300, 600)
        assertEquals(600 to 600, com.kgps.result.photo.PassportPhotoExporter.readJpegDpi(patched600))
        assertEquals(injected300.size, patched600.size)

        // Binary-search JPEG quality picks highest quality strictly under byte limit
        val (bestQ, bestBytes) = com.kgps.result.photo.PassportPhotoExporter.findMaxQualityUnderLimit(
            maxBytes = 50_000,
            encodeAtQuality = { q -> ByteArray(q * 600) }
        )
        assertEquals(83, bestQ) // 83 * 600 = 49,800 <= 50,000; 84 * 600 = 50,400 > 50,000
        assertTrue(bestBytes.size <= 50_000)

        // Lightweight portrait enhancer preserves dimensions and lifts dark midtones slightly
        val w = 8
        val h = 8
        val darkPx = (0xFF shl 24) or (80 shl 16) or (70 shl 8) or 60
        val pixels = IntArray(w * h) { darkPx }
        val enhanced = com.kgps.result.photo.PassportPhotoExporter.enhancePortraitPixels(pixels, w, h)
        assertEquals(pixels.size, enhanced.size)
        val centerR = (enhanced[4 * w + 4] shr 16) and 0xFF
        assertTrue("Expected subtle shadow lift above 80, got $centerR", centerR > 80)

        // Filename builder sanitizes unsafe path characters cleanly
        val spec = com.kgps.result.photo.PassportExportSpec(
            size = s35,
            dpi = com.kgps.result.photo.PassportExportDpi.DPI_300,
            format = com.kgps.result.photo.PassportExportFormat.JPEG
        )
        val name = com.kgps.result.photo.PassportPhotoExporter.buildSuggestedFileName("রাফি / ইসলাম?", spec, 82_000)
        assertTrue(name.endsWith("_35x45_300dpi_81kb.jpg"))
        assertFalse(name.contains("/"))
        assertFalse(name.contains("?"))
    }

    @Test
    fun passportPhotoExporterResizePresetsAndCustomPixelsWork() {
        val exporter = com.kgps.result.photo.PassportPhotoExporter
        val p300 = com.kgps.result.photo.PassportExportResizePreset.PX_300X300
        val pSig = com.kgps.result.photo.PassportExportResizePreset.PX_300X80
        val p600 = com.kgps.result.photo.PassportExportResizePreset.PX_600X600

        val spec300 = com.kgps.result.photo.PassportExportSpec(
            customWidthPx = p300.widthPx,
            customHeightPx = p300.heightPx,
            resizeFitMode = p300.defaultFitMode
        )
        val specSig = com.kgps.result.photo.PassportExportSpec(
            customWidthPx = pSig.widthPx,
            customHeightPx = pSig.heightPx,
            resizeFitMode = pSig.defaultFitMode
        )
        val spec600 = com.kgps.result.photo.PassportExportSpec(
            customWidthPx = p600.widthPx,
            customHeightPx = p600.heightPx,
            resizeFitMode = p600.defaultFitMode
        )
        assertEquals(300 to 300, exporter.pixelDimensions(spec300))
        assertEquals(300 to 80, exporter.pixelDimensions(specSig))
        assertEquals(600 to 600, exporter.pixelDimensions(spec600))
        assertEquals(com.kgps.result.photo.PassportResizeFitMode.FIT_WHITE_PAD, pSig.defaultFitMode)
        assertEquals(com.kgps.result.photo.PassportResizeFitMode.CROP_FILL, p300.defaultFitMode)

        // Clamping guards extreme values safely
        val clamped = com.kgps.result.photo.PassportExportSpec(customWidthPx = 5, customHeightPx = 99999)
        assertEquals(32 to 4096, exporter.pixelDimensions(clamped))

        // Suggested filename reflects exact pixel resize dimensions
        val fileName = exporter.buildSuggestedFileName("তানভীর", specSig, 12_000)
        assertEquals("Photo_তানভীর_300x80px_12kb.jpg", fileName)
        assertTrue(exporter.KB_LIMIT_PRESETS.contains(60))
    }

    @Test
    fun master1080DefaultsBrightnessLevel4AndCleanUpscaleWork() {
        // Default brightness is level 4 (4% = 0.04f)
        assertEquals(0.04f, PassportEditSettings.DEFAULT_BRIGHTNESS, 0.0001f)
        assertEquals(0.04f, PassportEditSettings().brightness, 0.0001f)

        // Storage constants follow 1080px / 82% JPEG spec
        assertEquals(1080, StudentPhotoStore.MAX_PORTRAIT_PX)
        assertEquals(1080, StudentPhotoStore.MAX_MASTER_PX)
        assertEquals(82, StudentPhotoStore.JPEG_QUALITY)
        assertEquals(82, StudentPhotoStore.MASTER_JPEG_QUALITY)

        // High-res save dimensions preserve exact passport aspect ratios
        val s35 = com.kgps.result.photo.PassportPhotoSize.MM_35X45
        val s45 = com.kgps.result.photo.PassportPhotoSize.MM_45X55
        assertEquals(840, s35.saveWidth)
        assertEquals(1080, s35.saveHeight)
        assertEquals(s35.aspect, s35.saveWidth.toFloat() / s35.saveHeight.toFloat(), 0.0005f)
        assertEquals(s45.aspect, s45.saveWidth.toFloat() / s45.saveHeight.toFloat(), 0.0005f)
        assertTrue(kotlin.math.max(s45.saveWidth, s45.saveHeight) <= 1080)

        // Bilinear 2x upscaler doubles dimensions and interpolates smoothly
        val black = (0xFF shl 24)
        val white = (0xFF shl 24) or (255 shl 16) or (255 shl 8) or 255
        val small = intArrayOf(
            black, white,
            black, white
        )
        val upscaled = com.kgps.result.photo.PassportPhotoExporter.upscalePixelsBilinear(
            pixels = small,
            srcW = 2,
            srcH = 2,
            dstW = 4,
            dstH = 4
        )
        assertEquals(16, upscaled.size)
        val leftR = (upscaled[0] shr 16) and 0xFF
        val midR = (upscaled[1] shr 16) and 0xFF
        val rightR = (upscaled[3] shr 16) and 0xFF
        assertEquals(0, leftR)
        assertEquals(255, rightR)
        assertTrue("Expected smooth midpoint between 0 and 255, got $midR", midR in 70..100)

        // Edge-preserving enhancer softens isolated 2-step speckle on flat bright surface (no amplification)
        val flat = IntArray(8 * 8) { (0xFF shl 24) or (240 shl 16) or (240 shl 8) or 240 }
        flat[4 * 8 + 4] = (0xFF shl 24) or (242 shl 16) or (242 shl 8) or 242
        val smoothed = com.kgps.result.photo.PassportPhotoExporter.enhancePortraitPixels(
            pixels = flat,
            width = 8,
            height = 8,
            sharpenAmount = 0.5f,
            clarityLift = 0f
        )
        val speckleR = (smoothed[4 * 8 + 4] shr 16) and 0xFF
        assertTrue("Expected speckle <= 242 (not amplified), got $speckleR", speckleR <= 242)
    }

    @Test
    fun edgeBackgroundMatchingAndSmartTopCropBalanceSquareResize() {
        val exporter = com.kgps.result.photo.PassportPhotoExporter
        val w = 32
        val h = 100
        val studioBlue = (0xFF shl 24) or (217 shl 16) or (236 shl 8) or 255 // #D9ECFF
        val hair = (0xFF shl 24) or (30 shl 16) or (28 shl 8) or 30
        val pixels = IntArray(w * h) { idx ->
            val y = idx / w
            val x = idx % w
            if (y >= 22 && x in 8..24) hair else studioBlue
        }

        // Detects uniform studio background seamlessly
        val detectedBg = exporter.detectEdgeBackgroundColor(pixels, w, h)
        assertEquals(studioBlue, detectedBg)

        // Detects exact excess top blank rows (22 rows before hair starts)
        val blankRows = exporter.detectTopBlankRows(pixels, w, h, studioBlue)
        assertEquals(22, blankRows)

        // Smart top crop trims excess headroom while leaving ~6% margin (6px) above hair -> cropY = 16
        val cropY = exporter.computeSmartTopCropY(srcH = h, cropH = 78, topBlankRows = blankRows)
        assertEquals(16, cropY)

        // Fallback safely returns null for busy mixed-color edges
        val busy = IntArray(w * h) { idx ->
            val r = (idx * 37) and 0xFF
            val g = (idx * 91) and 0xFF
            val b = (idx * 17) and 0xFF
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        assertNull(exporter.detectEdgeBackgroundColor(busy, w, h))

        // Without excess top blank rows, keeps gentle 20% anchor
        assertEquals(4, exporter.computeSmartTopCropY(srcH = 100, cropH = 80, topBlankRows = 4))
    }

    @Test
    fun modNetLetterboxAndUnletterboxPreserveAspectAndClampAlpha() {
        val engine = com.kgps.result.photo.ModNetMattingEngine

        // Portrait 3:4 -> centered horizontally in 512x512 square
        val portrait = engine.computeLetterbox(srcW = 900, srcH = 1200, targetSize = 512)
        assertEquals(384, portrait.dstWidth)
        assertEquals(512, portrait.dstHeight)
        assertEquals(64, portrait.dstLeft)
        assertEquals(0, portrait.dstTop)

        // Small grid round-trip check
        val box = engine.computeLetterbox(srcW = 20, srcH = 10, targetSize = 16)
        assertEquals(16, box.dstWidth)
        assertEquals(8, box.dstHeight)
        assertEquals(0, box.dstLeft)
        assertEquals(4, box.dstTop)

        val square = FloatArray(16 * 16) { -0.2f }
        for (y in box.dstTop until (box.dstTop + box.dstHeight)) {
            for (x in box.dstLeft until (box.dstLeft + box.dstWidth)) {
                square[y * 16 + x] = if (x == 0 && y == box.dstTop) 1.5f else 0.75f
            }
        }
        val (unpadded, outW, outH) = engine.unletterboxMask(square, box)
        assertEquals(16, outW)
        assertEquals(8, outH)
        assertEquals(1.0f, unpadded[0], 0.0001f)
        assertEquals(0.75f, unpadded[1], 0.0001f)
    }

    @Test
    fun compositeBackgroundPixelsRefinesTealTuftsAndProtectsHeadbandAndSkin() {
        val w = 64
        val h = 64
        fun argb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

        val tealWall = argb(55, 165, 160)
        val tealTuft = argb(55, 126, 130)       // exact RGB from top-right hair tuft
        val paleCyanPeel = argb(151, 185, 197)  // exact RGB from peeling wall paint next to hair
        val tealTintedHair = argb(50, 73, 74)   // exact RGB from hair crown teal spill
        val darkHair = argb(48, 46, 46)
        val whiteHeadband = argb(232, 232, 236)
        val earSkin = argb(185, 139, 124)
        val newSkyBlue = argb(75, 166, 237)

        val src = IntArray(w * h) { tealWall }
        val mask = FloatArray(w * h) { 0f }

        // Subject circle-ish region centered at x=32, y=36
        for (y in 18..58) {
            for (x in 18..46) {
                src[y * w + x] = darkHair
                mask[y * w + x] = 1.0f
            }
        }
        // White headband on left rim (x=18..19, y=24..36)
        for (y in 24..36) {
            src[y * w + 18] = whiteHeadband
            src[y * w + 19] = whiteHeadband
            mask[y * w + 18] = 0.95f
            mask[y * w + 19] = 1.0f
        }
        // Warm ear skin on right rim (x=45..46, y=34..42)
        for (y in 34..42) {
            src[y * w + 45] = earSkin
            src[y * w + 46] = earSkin
            mask[y * w + 45] = 1.0f
            mask[y * w + 46] = 0.95f
        }
        // Teal wall tuft & pale cyan peel falsely kept with high MODNet confidence on top-right rim
        src[18 * w + 42] = tealTuft
        mask[18 * w + 42] = 0.92f
        src[19 * w + 42] = paleCyanPeel
        mask[19 * w + 42] = 0.90f
        // Teal-tinted hair crown pixel just inside rim
        src[18 * w + 32] = tealTintedHair
        mask[18 * w + 32] = 0.98f

        val out = PassportPhotoEngine.compositeBackgroundPixels(
            srcPixels = src,
            w = w,
            h = h,
            mask = mask,
            maskW = w,
            maskH = h,
            bgColor = newSkyBlue,
            featherAmount = 0.55f,
            usedFallbackMask = false
        )

        // 1) Teal tuft & pale cyan peel MUST be erased to clean sky blue!
        assertEquals("Teal tuft should be erased to sky blue", newSkyBlue, out[18 * w + 42])
        val peelOut = out[19 * w + 42]
        val peelR = (peelOut shr 16) and 0xFF
        val peelB = peelOut and 0xFF
        assertTrue("Pale cyan peel should blend cleanly toward sky blue, got rgb($peelR,${(peelOut shr 8) and 0xFF},$peelB)", peelB - peelR > 100)

        // 2) Teal-tinted hair crown must have green/cyan spill removed (stay dark & neutral!)
        val hairOut = out[18 * w + 32]
        val hR = (hairOut shr 16) and 0xFF
        val hG = (hairOut shr 8) and 0xFF
        val hB = hairOut and 0xFF
        assertTrue("Hair crown green spill must be suppressed, got rgb($hR,$hG,$hB)", (hG - hR) <= 8 && (hB - hR) <= 8)

        // 3) Solid white headband on left edge MUST remain bright white!
        val hbOut = out[30 * w + 18]
        val hbR = (hbOut shr 16) and 0xFF
        val hbG = (hbOut shr 8) and 0xFF
        val hbB = hbOut and 0xFF
        assertTrue("White headband must stay bright white, got rgb($hbR,$hbG,$hbB)", hbR >= 215 && hbG >= 215 && hbB >= 215)

        // 4) Ear skin on right edge MUST stay warm skin!
        val skinOut = out[38 * w + 46]
        val sR = (skinOut shr 16) and 0xFF
        val sG = (skinOut shr 8) and 0xFF
        val sB = skinOut and 0xFF
        assertTrue("Ear skin must stay warm, got rgb($sR,$sG,$sB)", sR > sG + 25 && sG > sB)

        // 5) Neutral white shirt against white wall MUST stay untouched!
        val whiteWall = argb(242, 242, 242)
        val whiteShirt = argb(238, 238, 240)
        val srcWhite = IntArray(w * h) { whiteWall }
        for (y in 20..56) for (x in 20..44) srcWhite[y * w + x] = whiteShirt
        val outWhite = PassportPhotoEngine.compositeBackgroundPixels(
            srcPixels = srcWhite,
            w = w,
            h = h,
            mask = FloatArray(w * h) { idx ->
                val y = idx / w
                val x = idx % w
                if (y in 20..56 && x in 20..44) 1f else 0f
            },
            maskW = w,
            maskH = h,
            bgColor = newSkyBlue,
            featherAmount = 0.55f
        )
        assertEquals("White shirt vs white wall must remain solid", whiteShirt, outWhite[35 * w + 21])
    }

    @Test
    fun modNetTwoPassCropAndFusionRefineHeadRegionSmoothly() {
        val engine = com.kgps.result.photo.ModNetMattingEngine

        // Distant face gets a zoomed head+shoulder crop box
        val crop = engine.computeHeadShoulderCropRect(
            srcW = 1000,
            srcH = 1200,
            faceLeft = 360f,
            faceTop = 260f,
            faceRight = 600f,
            faceBottom = 560f
        )
        assertNotNull(crop)
        assertTrue(crop!![0] < 360 && crop[2] > 600)
        assertTrue(crop[1] < 260 && crop[3] > 560)
        assertTrue((crop[2] - crop[0]) < 900)

        // Close-up face filling most of the frame skips redundant second pass
        assertNull(
            engine.computeHeadShoulderCropRect(
                srcW = 500,
                srcH = 600,
                faceLeft = 80f,
                faceTop = 80f,
                faceRight = 420f,
                faceBottom = 460f
            )
        )

        // Fusion updates interior smoothly while leaving exterior untouched
        val base = FloatArray(100 * 100) { 0.8f }
        val sub = FloatArray(40 * 40) { 0.1f }
        val fused = engine.fuseRefinedSubMask(
            baseMask = base,
            baseW = 100,
            baseH = 100,
            subMask = sub,
            subW = 40,
            subH = 40,
            cropRect = intArrayOf(30, 30, 70, 70),
            srcW = 100,
            srcH = 100
        )
        assertEquals(0.8f, fused[5 * 100 + 5], 0.001f)
        assertTrue("Center should strongly reflect refined sub-mask", fused[50 * 100 + 50] < 0.25f)
    }

    @Test
    fun softBrushDabErasesRestoresAndRecordsExactUndo() {
        val w = 32
        val h = 32
        val mask = FloatArray(w * h) { 1f }
        val undo = HashMap<Int, Float>()

        // Erase center circle
        com.kgps.result.ui.components.applySoftBrushDab(
            mask = mask,
            maskW = w,
            maskH = h,
            cx = 16f,
            cy = 16f,
            radiusPx = 6f,
            targetAlpha = 0f,
            strength = 1f,
            undoMap = undo
        )
        assertEquals(0f, mask[16 * w + 16], 0.01f)
        assertEquals(1f, mask[2 * w + 2], 0.001f)
        assertTrue(undo.containsKey(16 * w + 16))

        // Restore center circle
        com.kgps.result.ui.components.applySoftBrushDab(
            mask = mask,
            maskW = w,
            maskH = h,
            cx = 16f,
            cy = 16f,
            radiusPx = 4f,
            targetAlpha = 1f,
            strength = 1f
        )
        assertEquals(1f, mask[16 * w + 16], 0.01f)
    }
}
