import Foundation
import Combine

@MainActor
final class AzkarStore: ObservableObject {
    @Published private(set) var textItems: [Dhikr] = []
    @Published private(set) var photoItems: [PhotoDhikr] = []
    @Published private(set) var photoCategories: [PhotoCategory] = []
    @Published var selectedTab = 0
    @Published var selectedTextID: String?
    @Published var selectedPhotoID: String?
    @Published var selectedCategoryID: String?
    @Published var autoRestart = true

    private var undoStack: [AzkarSnapshot] = []
    private var redoStack: [AzkarSnapshot] = []
    private let files = FileManager.default
    private var root: URL { files.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0].appendingPathComponent("AzkarMuslim", isDirectory: true) }
    private var images: URL { root.appendingPathComponent("Images", isDirectory: true) }
    private var dataURL: URL { root.appendingPathComponent("library.json") }
    private var preferencesURL: URL { root.appendingPathComponent("preferences.json") }

    func loadInitialState() {
        autoRestart = UserDefaults.standard.object(forKey: "azkar.autoRestart") as? Bool ?? true
        do {
            try files.createDirectory(at: images, withIntermediateDirectories: true)
            if let data = try? Data(contentsOf: dataURL),
               let snapshot = try? JSONDecoder().decode(AzkarSnapshot.self, from: data) {
                textItems = snapshot.textItems
                photoItems = snapshot.photoItems
                photoCategories = snapshot.photoCategories
            } else {
                textItems = Self.defaultDhikr
                photoItems = []
                photoCategories = []
                persist()
            }
        } catch {
            textItems = Self.defaultDhikr
        }
        selectedTextID = textItems.first?.id
        selectedPhotoID = photoItems.first?.id
        selectedCategoryID = photoCategories.first?.id
    }

    func setAutoRestart(_ enabled: Bool) {
        autoRestart = enabled
        UserDefaults.standard.set(enabled, forKey: "azkar.autoRestart")
    }

    private static let defaultDhikr: [Dhikr] = [
        Dhikr(id: "1", text: "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", target: 100),
        Dhikr(id: "2", text: "سُبْحَانَ اللَّهِ الْعَظِيمِ", target: 100),
        Dhikr(id: "3", text: "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ", target: 100),
        Dhikr(id: "4", text: "الْحَمْدُ لِلَّهِ", target: 33),
        Dhikr(id: "5", text: "اللَّهُ أَكْبَرُ", target: 33),
        Dhikr(id: "6", text: "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", target: 100),
        Dhikr(id: "7", text: "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ", target: 10),
        Dhikr(id: "8", text: "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", target: 100)
    ]

    private var snapshot: AzkarSnapshot {
        AzkarSnapshot(textItems: textItems, photoItems: photoItems, photoCategories: photoCategories)
    }

    private func checkpoint() {
        undoStack.append(snapshot)
        if undoStack.count > 50 { undoStack.removeFirst() }
        redoStack.removeAll()
    }

    private func persist() {
        do {
            try files.createDirectory(at: root, withIntermediateDirectories: true)
            let data = try JSONEncoder().encode(snapshot)
            try data.write(to: dataURL, options: .atomic)
        } catch { }
    }

    private func apply(_ value: AzkarSnapshot) {
        textItems = value.textItems
        photoItems = value.photoItems
        photoCategories = value.photoCategories
        persist()
    }

    func undo() {
        guard let previous = undoStack.popLast() else { return }
        redoStack.append(snapshot)
        apply(previous)
    }

    func redo() {
        guard let next = redoStack.popLast() else { return }
        undoStack.append(snapshot)
        apply(next)
    }

    func addDhikr(text: String, target: Int) {
        let value = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !value.isEmpty, target > 0 else { return }
        checkpoint()
        let item = Dhikr(text: value, target: target)
        textItems.append(item)
        selectedTextID = item.id
        persist()
    }

    func updateDhikr(_ item: Dhikr) {
        guard let index = textItems.firstIndex(where: { $0.id == item.id }) else { return }
        checkpoint()
        textItems[index] = item
        persist()
    }

    func deleteDhikr(_ id: String) {
        checkpoint()
        textItems.removeAll { $0.id == id }
        selectedTextID = textItems.first?.id
        persist()
    }

    func incrementText(_ id: String) {
        guard let index = textItems.firstIndex(where: { $0.id == id }) else { return }
        var item = textItems[index]
        item.count += 1
        if item.count >= item.target && autoRestart { item.count = 0 }
        textItems[index] = item
        persist()
    }

    func resetText(_ id: String) {
        guard let index = textItems.firstIndex(where: { $0.id == id }) else { return }
        textItems[index].count = 0
        persist()
    }

    func toggleTextFavorite(_ id: String) {
        guard let index = textItems.firstIndex(where: { $0.id == id }) else { return }
        checkpoint()
        textItems[index].isFavorite.toggle()
        persist()
    }

    func addCategory(_ name: String) {
        let value = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !value.isEmpty, !photoCategories.contains(where: { $0.name.localizedCaseInsensitiveCompare(value) == .orderedSame }) else { return }
        checkpoint()
        let category = PhotoCategory(id: UUID().uuidString, name: value)
        photoCategories.append(category)
        selectedCategoryID = category.id
        persist()
    }

    func renameCategory(_ id: String, name: String) {
        guard let index = photoCategories.firstIndex(where: { $0.id == id }) else { return }
        let value = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !value.isEmpty else { return }
        checkpoint()
        photoCategories[index].name = value
        persist()
    }

    func deleteCategory(_ id: String) {
        checkpoint()
        let doomed = photoItems.filter { $0.categoryID == id }
        doomed.forEach { try? files.removeItem(at: images.appendingPathComponent($0.imageFileName)) }
        photoItems.removeAll { $0.categoryID == id }
        photoCategories.removeAll { $0.id == id }
        selectedCategoryID = photoCategories.first?.id
        selectedPhotoID = visiblePhotos.first?.id
        persist()
    }

    var visiblePhotos: [PhotoDhikr] {
        guard let selectedCategoryID else { return photoItems }
        return photoItems.filter { $0.categoryID == selectedCategoryID }
    }

    func addPhotos(_ dataItems: [Data], target: Int = 3) {
        guard let categoryID = selectedCategoryID else { return }
        checkpoint()
        for data in dataItems {
            let name = UUID().uuidString + ".jpg"
            do {
                try data.write(to: images.appendingPathComponent(name), options: .atomic)
                photoItems.append(PhotoDhikr(id: UUID().uuidString, imageFileName: name, target: target, count: 0, categoryID: categoryID, isFavorite: false))
            } catch { }
        }
        selectedPhotoID = visiblePhotos.last?.id
        persist()
    }

    func imageURL(for item: PhotoDhikr) -> URL { images.appendingPathComponent(item.imageFileName) }

    func incrementPhoto(_ id: String) {
        guard let index = photoItems.firstIndex(where: { $0.id == id }) else { return }
        photoItems[index].count += 1
        if photoItems[index].count >= photoItems[index].target && autoRestart { photoItems[index].count = 0 }
        persist()
    }

    func updatePhotoTarget(_ id: String, target: Int) {
        guard target > 0, let index = photoItems.firstIndex(where: { $0.id == id }) else { return }
        checkpoint()
        photoItems[index].target = target
        photoItems[index].count = min(photoItems[index].count, target)
        persist()
    }

    func togglePhotoFavorite(_ id: String) {
        guard let index = photoItems.firstIndex(where: { $0.id == id }) else { return }
        checkpoint()
        photoItems[index].isFavorite.toggle()
        persist()
    }

    func deletePhoto(_ id: String) {
        guard let item = photoItems.first(where: { $0.id == id }) else { return }
        checkpoint()
        try? files.removeItem(at: imageURL(for: item))
        photoItems.removeAll { $0.id == id }
        selectedPhotoID = visiblePhotos.first?.id
        persist()
    }

    // The portable backup embeds every imported image, not just its filename.
    func backupData() -> Data? {
        var embedded: [String: Data] = [:]
        for item in photoItems {
            if let bytes = try? Data(contentsOf: imageURL(for: item)) {
                embedded[item.imageFileName] = bytes
            }
        }
        let payload = AzkarBackupPayload(schemaVersion: 1, snapshot: snapshot, imageData: embedded)
        return try? JSONEncoder().encode(payload)
    }

    func restoreBackup(_ data: Data) throws {
        let decoder = JSONDecoder()
        let value: AzkarSnapshot
        var embedded: [String: Data] = [:]
        if let payload = try? decoder.decode(AzkarBackupPayload.self, from: data) {
            value = payload.snapshot
            embedded = payload.imageData
        } else {
            // Backward compatibility with the earlier JSON-only backup.
            value = try decoder.decode(AzkarSnapshot.self, from: data)
        }
        try files.createDirectory(at: images, withIntermediateDirectories: true)
        for (name, bytes) in embedded {
            let safeName = URL(fileURLWithPath: name).lastPathComponent
            guard safeName == name else { continue }
            try bytes.write(to: images.appendingPathComponent(safeName), options: .atomic)
        }
        checkpoint()
        apply(value)
    }
}
