package com.musicium.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class AppShareTest {
    @Test fun shareTextMentionsWebsite() {
        assertTrue(AppShare.TEXT.contains(AppShare.WEBSITE))
        assertTrue(AppShare.TEXT.contains("Musicium"))
    }
}
