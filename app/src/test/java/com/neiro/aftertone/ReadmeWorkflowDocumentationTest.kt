package com.neiro.aftertone

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadmeWorkflowDocumentationTest {
    @Test
    fun readmeDocumentsActualPushPullRequestAndManualVerificationTriggers() {
        val readme = File("../README.md").readText()
        val workflow = File("../.github/workflows/android-apk.yml").readText()

        assertTrue(readme.contains("pushes to `main`"))
        assertTrue(readme.contains("pull requests targeting `main`"))
        assertTrue(readme.contains("manual verification runs"))
        assertTrue(readme.contains("It does not publish a GitHub Release."))
        assertFalse(readme.contains("when a release is created"))
        assertTrue(workflow.contains("push:"))
        assertTrue(workflow.contains("pull_request:"))
        assertTrue(workflow.contains("workflow_dispatch"))
        assertTrue(workflow.contains("branches: [main]"))
    }
}
