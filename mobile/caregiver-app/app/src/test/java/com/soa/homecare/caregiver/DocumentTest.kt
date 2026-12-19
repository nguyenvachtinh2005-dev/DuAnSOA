package com.soa.homecare.caregiver

import com.google.gson.Gson
import com.soa.homecare.caregiver.feature.account.Document
import com.soa.homecare.caregiver.feature.account.DocumentApi
import com.soa.homecare.caregiver.feature.account.DocumentForm
import org.junit.Assert.*
import org.junit.Test
import retrofit2.http.POST

class DocumentTest {
    @Test fun pendingIncludesChangesToApprovedDocuments() {
        val json = """{"id":1,"document_name":"A","document_type":"B","document_url":"https://example.org","verification_status":"APPROVED","pending_change":{"action":"DELETE"}}"""
        val doc = Gson().fromJson(json, Document::class.java)
        assertTrue(doc.pending)
        assertFalse(doc.copy(change = null).pending)
        assertTrue(doc.copy(change = null, status = "PENDING").pending)
        assertFalse(doc.copy(change = null, status = "REJECTED").pending)
    }

    @Test fun deleteOnlySubmitsARequest() {
        val method = DocumentApi::class.java.declaredMethods.single { it.name == "remove" }
        assertEquals("api/caregivers/documents/{id}/request-delete", method.getAnnotation(POST::class.java)?.value)
    }

    @Test fun formRequiresNameTypeAndLink() {
        val form = DocumentForm("Diploma", "Nursing", "https://example.org/doc")
        assertTrue(form.valid)
        assertFalse(form.copy(url = "").valid)
        assertFalse(form.copy(type = "  ").valid)
        assertFalse(form.copy(name = "x".repeat(256)).valid)
    }
}
