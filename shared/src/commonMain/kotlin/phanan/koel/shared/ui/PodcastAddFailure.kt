package phanan.koel.shared.ui

import phanan.koel.shared.api.HttpResponseException

object PodcastAddFailure {
    fun message(error: Throwable?): String =
        if ((error as? HttpResponseException)?.isConflict == true) {
            "You are already subscribed to this podcast."
        } else {
            "Something wrong happened. Please try again."
        }
}
