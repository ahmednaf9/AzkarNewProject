import Foundation

struct Dhikr: Identifiable, Codable, Equatable {
    var id: String
    var text: String
    var target: Int
    var count: Int
    var isFavorite: Bool

    init(
        id: String = UUID().uuidString,
        text: String,
        target: Int,
        count: Int = 0,
        isFavorite: Bool = false
    ) {
        self.id = id
        self.text = text
        self.target = target
        self.count = count
        self.isFavorite = isFavorite
    }
}

struct PhotoCategory: Identifiable, Codable, Equatable {
    var id: String
    var name: String
}

struct PhotoDhikr: Identifiable, Codable, Equatable {
    var id: String
    var imageFileName: String
    var target: Int
    var count: Int
    var categoryID: String
    var isFavorite: Bool
}

struct AzkarSnapshot: Codable, Equatable {
    var textItems: [Dhikr]
    var photoItems: [PhotoDhikr]
    var photoCategories: [PhotoCategory]
}


struct AzkarBackupPayload: Codable {
    var schemaVersion: Int
    var snapshot: AzkarSnapshot
    var imageData: [String: Data]
}
