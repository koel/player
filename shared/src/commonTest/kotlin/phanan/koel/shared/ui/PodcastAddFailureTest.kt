package phanan.koel.shared.ui

import phanan.koel.shared.api.HttpResponseException
import kotlin.test.Test
import kotlin.test.assertEquals

class PodcastAddFailureTest {
    @Test
    fun saysWhenThePodcastIsAlreadySubscribed() {
        assertEquals("You are already subscribed to this podcast.", PodcastAddFailure.message(HttpResponseException(409, "")))
        assertEquals("Something wrong happened. Please try again.", PodcastAddFailure.message(HttpResponseException(500, "")))
        assertEquals("Something wrong happened. Please try again.", PodcastAddFailure.message(IllegalStateException("offline")))
        assertEquals("Something wrong happened. Please try again.", PodcastAddFailure.message(null))
    }
}
