@preconcurrency import Shared
import SwiftUI

/// A list's sort field and order, remembered per list across launches.
struct SortSetting: Equatable {
    var field: String
    var order: Shared.SortOrder

    static var defaults = UserDefaults.standard

    /// Falls back when the remembered field isn't among `options`, such as Custom Order on a server without it.
    static func remembered(for key: String, among options: [SortOption]? = nil, default fallback: SortSetting) -> SortSetting {
        guard let saved = defaults.dictionary(forKey: storageKey(key)) as? [String: String],
              let field = saved["field"],
              options?.contains(where: { $0.field == field }) ?? true
        else { return fallback }
        return SortSetting(field: field, order: saved["order"] == Shared.SortOrder.desc.value ? .desc : .asc)
    }

    func remember(for key: String) {
        Self.defaults.set(["field": field, "order": order.value], forKey: Self.storageKey(key))
    }

    private static func storageKey(_ key: String) -> String { "sort.\(key)" }
}

/// Whether a collection list shows a grid of covers or rows, remembered per list across launches like its sort.
enum CollectionLayout: String, CaseIterable {
    case grid
    case list

    var label: String {
        switch self {
        case .grid: "Grid"
        case .list: "List"
        }
    }

    var systemImage: String {
        switch self {
        case .grid: "square.grid.2x2"
        case .list: "list.bullet"
        }
    }

    static func remembered(for key: String) -> CollectionLayout {
        SortSetting.defaults.string(forKey: storageKey(key)).flatMap(CollectionLayout.init(rawValue:)) ?? .grid
    }

    func remember(for key: String) {
        SortSetting.defaults.set(rawValue, forKey: Self.storageKey(key))
    }

    private static func storageKey(_ key: String) -> String { "layout.\(key)" }
}

/// A toolbar menu that picks a sort field and flips the order when the same field is picked again.
struct SortMenu: View {
    let options: [SortOption]
    let field: String
    let order: Shared.SortOrder
    var layout: Binding<CollectionLayout>?
    let onChange: (_ field: String, _ order: Shared.SortOrder) -> Void

    var body: some View {
        Menu {
            if let layout {
                Picker("Layout", selection: layout) {
                    ForEach(CollectionLayout.allCases, id: \.self) { option in
                        Label(option.label, systemImage: option.systemImage)
                    }
                }
                .pickerStyle(.inline)
                .labelsHidden()
                Divider()
            }
            ForEach(options, id: \.field) { option in
                Button {
                    onChange(option.field, option.field == field ? order.toggled() : .asc)
                } label: {
                    if option.field == field {
                        Label(option.label, systemImage: order == .asc ? "chevron.up" : "chevron.down")
                    } else {
                        Text(option.label)
                    }
                }
            }
        } label: {
            Label("Sort", systemImage: "line.3.horizontal.decrease")
        }
    }
}
