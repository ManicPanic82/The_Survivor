package com.manicpanic82.survivor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowledgeValidationTest {

    private fun record(
        id: String = "rec-1",
        version: String = "1.2.3",
        title: String = "Title",
        severity: Severity = Severity.MODERATE,
        reviewStatus: ReviewStatus = ReviewStatus.REVIEWED,
        steps: List<String> = listOf("Step"),
        checksum: String = "a".repeat(64),
    ) = KnowledgeRecord(
        id = id, version = version, title = title, domain = "test", severity = severity,
        sourceOrg = "Test Org", reviewStatus = reviewStatus, steps = steps,
        warnings = emptyList(), contraindications = emptyList(), checksum = checksum,
    )

    @Test fun `valid reviewed record has no issues`() {
        val r = record()
        assertTrue(r.validate().isEmpty())
        assertTrue(r.isValid())
    }

    @Test fun `valid sample record passes with only unverified-checksum warning`() {
        val sample = SampleKnowledge.records.first()
        assertTrue("sample must be valid (warnings allowed): ${sample.validate()}", sample.isValid())
        assertTrue(sample.validate().contains(ValidationIssue.UNVERIFIED_CHECKSUM))
        assertFalse(sample.validate().any { it.invalid })
    }

    @Test fun `every sample record is valid`() {
        SampleKnowledge.records.forEach { r ->
            assertTrue("${r.id} must validate: ${r.validate()}", r.isValid())
        }
    }

    @Test fun `reviewed record without checksum is invalid`() {
        val r = record(checksum = "")
        assertTrue(r.validate().contains(ValidationIssue.MISSING_CHECKSUM))
        assertFalse(r.isValid())
    }

    @Test fun `malformed checksum is invalid for reviewed and sample alike`() {
        assertTrue(record(checksum = "not-hex").validate().contains(ValidationIssue.MALFORMED_CHECKSUM))
        assertTrue(
            record(reviewStatus = ReviewStatus.SAMPLE_UNREVIEWED, checksum = "xyz")
                .validate().contains(ValidationIssue.MALFORMED_CHECKSUM),
        )
    }

    @Test fun `bad version is invalid`() {
        assertTrue(record(version = "1.0").validate().contains(ValidationIssue.BAD_VERSION))
        assertTrue(record(version = "v1.2.3").validate().contains(ValidationIssue.BAD_VERSION))
        assertTrue(record(version = "").validate().contains(ValidationIssue.BAD_VERSION))
        assertTrue(record(version = "1.2.3-beta.1").isValid())
    }

    @Test fun `empty steps are invalid`() {
        assertTrue(record(steps = emptyList()).validate().contains(ValidationIssue.EMPTY_STEPS))
        assertTrue(record(steps = listOf("   ")).validate().contains(ValidationIssue.EMPTY_STEPS))
    }

    @Test fun `blank id and title are invalid`() {
        val issues = record(id = "", title = " ").validate()
        assertTrue(issues.contains(ValidationIssue.BLANK_ID))
        assertTrue(issues.contains(ValidationIssue.BLANK_TITLE))
    }

    @Test fun `computed checksum is 64-hex and stable`() {
        val r = SampleKnowledge.records.first()
        val sum = r.computedChecksum()
        assertEquals(64, sum.length)
        assertTrue(Regex("^[0-9a-f]{64}$").matches(sum))
        assertEquals(sum, r.computedChecksum())
    }
}
