import Foundation
@preconcurrency import Shared

extension Error {
    var kotlinException: KotlinThrowable? {
        (self as NSError).userInfo["KotlinException"] as? KotlinThrowable
    }

    /// A request abandoned because its screen went away, which isn't a failure to report.
    var isCancellation: Bool {
        self is CancellationError || kotlinException is KotlinCancellationException
    }

    /// The Koel server rejected the credentials or session token.
    var isUnauthorized: Bool {
        (kotlinException as? HttpResponseException)?.isUnauthorized == true
    }
}
