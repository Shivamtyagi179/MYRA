package com.myra.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertIs

class DeviceCommandClassifierTest {
    private val classifier = DeviceCommandClassifier()

    @Test fun recognizesWakePrefixedCameraCommand() = assertEquals("open_camera", classifier.classify("Hey MYRA, open camera")?.toolName)
    @Test fun recognizesSupportedAppCommands() {
        assertEquals("open_maps", classifier.classify("open Maps")?.toolName)
        assertEquals("open_whatsapp", classifier.classify("Open WhatsApp")?.toolName)
    }
    @Test fun leavesUnrecognizedTextForTheAi() = assertNull(classifier.classify("Please tell me a joke"))
    @Test fun explicitMetadataCanRequireConfirmationAtAnyRisk() {
        val decision = PolicyEngine().evaluate(ToolDefinition("message", "Compose", RiskLevel.LOW, confirmationRequired = true), false)
        assertIs<PolicyDecision.RequireConfirmation>(decision)
    }
}
