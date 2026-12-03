import SwiftUI

/// Centered alerts like Flutter's, as a confirmation dialog points at whatever view it's attached to.
extension View {
    /// Asks before deleting or unsubscribing from `item`, which is set by a swipe, menu or button.
    func destructiveConfirmation<Item>(
        _ title: String,
        item: Binding<Item?>,
        actionLabel: String,
        message: @escaping (Item) -> String,
        action: @escaping (Item) -> Void
    ) -> some View {
        alert(title, isPresented: item.isPresent, presenting: item.wrappedValue) { confirmed in
            Button(actionLabel, role: .destructive) { action(confirmed) }
            Button("Cancel", role: .cancel) {}
        } message: { confirmed in
            Text(message(confirmed))
        }
    }

    /// Asks before an action on nothing in particular, such as logging out or removing every download.
    func destructiveConfirmation(
        _ title: String,
        isPresented: Binding<Bool>,
        actionLabel: String,
        message: String? = nil,
        action: @escaping () -> Void
    ) -> some View {
        alert(title, isPresented: isPresented) {
            Button(actionLabel, role: .destructive, action: action)
            Button("Cancel", role: .cancel) {}
        } message: {
            if let message { Text(message) }
        }
    }
}
