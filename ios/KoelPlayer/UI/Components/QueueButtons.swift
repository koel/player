import SwiftUI

struct PlayNextButton: View {
    let action: () -> Void

    var body: some View {
        Button("Play Next", systemImage: "text.line.first.and.arrowtriangle.forward", action: action)
    }
}

struct PlayLastButton: View {
    let action: () -> Void

    var body: some View {
        Button("Play Last", systemImage: "text.line.last.and.arrowtriangle.forward", action: action)
    }
}
