package com.kgps.result

import com.kgps.result.photo.QuickStudentPhotoStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickStudentPhotoStoreTest {

    private fun stu(id: String, cls: Int, roll: Int, name: String) =
        Student(id = id, cls = cls, roll = roll, name = name)

    @Test
    fun sortAndPickNextStudentFollowsRollAndMissingOnlyFilter() {
        val list = listOf(
            stu("s3", 5, 3, "রাফি"),
            stu("s1", 5, 1, "মীম"),
            stu("s2", 5, 2, "তানভীর"),
            stu("s4", 5, 4, "সুমাইয়া"),
            stu("other", 4, 1, "অন্য শ্রেণি")
        )
        val sorted = QuickStudentPhotoStore.sortStudentsByRoll(list, 5)
        assertEquals(listOf("s1", "s2", "s3", "s4"), sorted.map { it.id })

        // Normal progression advances sequentially and wraps back to roll 1
        assertEquals("s2", QuickStudentPhotoStore.pickNextStudentId(sorted, "s1", emptySet(), onlyMissing = false))
        assertEquals("s3", QuickStudentPhotoStore.pickNextStudentId(sorted, "s2", emptySet(), onlyMissing = false))
        assertEquals("s1", QuickStudentPhotoStore.pickNextStudentId(sorted, "s4", emptySet(), onlyMissing = false))

        // Missing-only skips students who already have photos
        val existing = setOf("s1", "s3")
        assertEquals("s2", QuickStudentPhotoStore.pickInitialStudentId(sorted, existing, onlyMissing = true))
        assertEquals("s4", QuickStudentPhotoStore.pickNextStudentId(sorted, "s2", existing, onlyMissing = true))
        assertEquals("s2", QuickStudentPhotoStore.pickNextStudentId(sorted, "s4", existing, onlyMissing = true))

        // When every student has a photo, missing-only returns null
        assertNull(
            QuickStudentPhotoStore.pickNextStudentId(
                sorted,
                "s4",
                setOf("s1", "s2", "s3", "s4"),
                onlyMissing = true
            )
        )
    }

    @Test
    fun galleryPathsAndFileNamesSanitizeSafely() {
        assertEquals("Pathshala/পঞ্চম_শ্রেণি", QuickStudentPhotoStore.buildGallerySubfolder("পঞ্চম শ্রেণি"))
        assertEquals("Pathshala/Class5", QuickStudentPhotoStore.buildGallerySubfolder("Class/5:*?"))
        assertEquals("Pathshala/General", QuickStudentPhotoStore.buildGallerySubfolder("   "))

        val fileName = QuickStudentPhotoStore.buildStudentGalleryFileName(
            roll = 7,
            name = "মাহিয়া / আক্তার?",
            timestampMs = 1_735_380_000_000L
        )
        assertTrue(fileName.startsWith("০৭_মাহিয়া_আক্তার_"))
        assertTrue(fileName.endsWith(".jpg"))
        assertTrue(!fileName.contains("/"))
        assertTrue(!fileName.contains("?"))
    }
}
