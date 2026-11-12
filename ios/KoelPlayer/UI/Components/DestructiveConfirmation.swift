import SwiftUI

extension View {
    /// Asks before deleting or unsubscribing from `item`, which is set by a swipe, menu or button.
    func destructiveConfirmation<Item>(
        _ title: String,
        item: Binding<Item?>,
        actionLabel: String,
        message: @escaping (Item) -> String,
        action: @escaping (Item) -> Void
    ) -> some View {
        confirmationDialog(
            title,
            isPresented: item.isPresent,
            titleVisibility: .visible,
            presenting: item.wrappedValue
        ) { confirmed in
            Button(actionLabel, role: .destructive) { action(confirmed) }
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
        confirmationDialog(title, isPresented: isPresented, titleVisibility: .visible) {
            Button(actionLabel, role: .destructive, action: action)
        } message: {
            if let message { Text(message) }
        }
    }
}
