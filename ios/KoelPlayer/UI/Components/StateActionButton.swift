import SwiftUI

extension View {
    /// The button under an empty, failed or offline message, as large as Play and Shuffle.
    func stateActionButtonStyle() -> some View {
        buttonStyle(.glass).controlSize(.large)
    }
}
