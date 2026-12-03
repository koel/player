import SwiftUI

extension View {
    /// An "Error" alert with OK, shown while `message` is set.
    func errorAlert(_ message: Binding<String?>) -> some View {
        alert("Error", isPresented: message.isPresent) {
            Button("OK", role: .cancel) {}
        } message: {
            Text(message.wrappedValue ?? "")
        }
    }
}
