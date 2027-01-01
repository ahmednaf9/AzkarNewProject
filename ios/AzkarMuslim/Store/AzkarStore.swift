import Foundation

@MainActor
final class AzkarStore: ObservableObject {
    @Published private(set) var textItems: [Dhikr] = []
    @Published private(set) var photoItems: [PhotoDhikr] = []
    @Published private(set) var photoCategories: [PhotoCategory] = []

    @Published var selectedTab = 0
    @Published var selectedTextID: String?
    @Published var selectedPhotoID: String?
    @Published var selectedCategoryID: String?

    private var undoStack: [AzkarSnapshot] = []
    private var redoStack: [AzkarSnapshot] = []

    func loadInitialState() {
        // Persistence and migration will be implemented after the storage format
        // is mapped against the Android Project 91 database and backup archive.
    }

    func recordUndoPoint() {
        let snapshot = AzkarSnapshot(
            textItems: textItems,
            photoItems: photoItems,
            photoCategories: photoCategories
        )
        undoStack.append(snapshot)
        if undoStack.count > 50 {
            undoStack.removeFirst(undoStack.count - 50)
        }
        redoStack.removeAll()
    }

    func undo() {
        guard let previous = undoStack.popLast() else { return }
        redoStack.append(
            AzkarSnapshot(
                textItems: textItems,
                photoItems: photoItems,
                photoCategories: photoCategories
            )
        )
        apply(previous)
    }

    func redo() {
        guard let next = redoStack.popLast() else { return }
        undoStack.append(
            AzkarSnapshot(
                textItems: textItems,
                photoItems: photoItems,
                photoCategories: photoCategories
            )
        )
        apply(next)
    }

    private func apply(_ snapshot: AzkarSnapshot) {
        textItems = snapshot.textItems
        photoItems = snapshot.photoItems
        photoCategories = snapshot.photoCategories
    }
}
