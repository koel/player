@preconcurrency import Shared

struct IndexedSection<Item>: Identifiable {
    let letter: String
    var items: [Item]

    var id: String { letter }
}

extension SectionIndex {
    func sections<Item>(_ items: [Item], name: (Item) -> String) -> [IndexedSection<Item>] {
        sections(names: items.map(name)).map { section in
            IndexedSection(letter: section.letter, items: section.positions.map { items[$0.intValue] })
        }
    }
}
