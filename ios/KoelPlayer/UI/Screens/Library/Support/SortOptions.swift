import Foundation
@preconcurrency import Shared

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
