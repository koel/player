package phanan.koel.shared.ui

import phanan.koel.shared.api.HttpResponseException

object PodcastAddFailure {
    private const val ALREADY_SUBSCRIBED = 409

    fun message(error: Throwable?): String =
        if ((error as? HttpResponseException)?.statusCode == ALREADY_SUBSCRIBED) {
            "You are already subscribed to this podcast."
        } else {
            "Something wrong happened. Please try again."
        }
}
