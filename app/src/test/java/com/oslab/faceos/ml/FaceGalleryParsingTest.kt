package com.oslab.faceos.ml

import org.junit.Assert.assertEquals
import org.junit.Test

class FaceGalleryParsingTest {
    @Test
    fun keepsValidEntriesWhenStoredRecordsAreMalformed() {
        val result = FaceGallery.parseRecords(3) { index ->
            when (index) {
                0 -> "Alice"
                1 -> null
                else -> throw IllegalArgumentException("damaged record")
            }
        }

        assertEquals(listOf("Alice"), result.entries)
        assertEquals(true, result.hasMalformedEntries)
    }

    @Test
    fun validatesEmbeddingShapeAndFiniteValues() {
        assertEquals(false, FaceGallery.isValidEmbedding(FloatArray(EdgeFaceRecognizer.EMBEDDING_SIZE - 1)))
        val nonFinite = FloatArray(EdgeFaceRecognizer.EMBEDDING_SIZE).apply { this[0] = Float.POSITIVE_INFINITY }
        assertEquals(false, FaceGallery.isValidEmbedding(nonFinite))
        assertEquals(true, FaceGallery.isValidEmbedding(FloatArray(EdgeFaceRecognizer.EMBEDDING_SIZE)))
    }
}
