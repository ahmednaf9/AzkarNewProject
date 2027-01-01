import SwiftUI
import PhotosUI
import UniformTypeIdentifiers

struct AzkarBackupDocument: FileDocument {
    static var readableContentTypes: [UTType] { [.json] }
    var data: Data
    init(data: Data = Data()) { self.data = data }
    init(configuration: ReadConfiguration) throws { data = configuration.file.regularFileContents ?? Data() }
    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper { FileWrapper(regularFileWithContents: data) }
}

struct ContentView: View {
    @EnvironmentObject private var store: AzkarStore
    @State private var showAdd = false
    @State private var editing: Dhikr?
    @State private var selectedPhotos: [PhotosPickerItem] = []
    @State private var showSettings = false
    @State private var showCategoryPrompt = false
    @State private var categoryName = ""
    @State private var editingCategoryID: String?
    @State private var favoritesOnly = false
    @State private var photoFavoritesOnly = false
    @State private var photoTargetEditing: PhotoDhikr?
    @State private var backup: AzkarBackupDocument?
    @State private var exportBackup = false
    @State private var importBackup = false
    @State private var errorMessage: String?
    @State private var fullScreenPhoto: PhotoDhikr?

    private var shownTexts: [Dhikr] { favoritesOnly ? store.textItems.filter(\.isFavorite) : store.textItems }
    private var shownPhotos: [PhotoDhikr] { photoFavoritesOnly ? store.photoItems.filter(\.isFavorite) : store.visiblePhotos }

    var body: some View {
        VStack(spacing: 0) {
            header
            HStack(spacing: 10) {
                tab("الأذكار المكتوبة", 0)
                tab("أذكار الصور", 1)
            }.padding(12)
            if store.selectedTab == 0 { writtenView } else { photosView }
        }
        .background(AzkarTheme.background.ignoresSafeArea())
        .onAppear { store.loadInitialState() }
        .onChange(of: selectedPhotos) { _, items in
            Task {
                var loaded: [Data] = []
                for item in items {
                    if let data = try? await item.loadTransferable(type: Data.self) { loaded.append(data) }
                }
                store.addPhotos(loaded)
                selectedPhotos = []
            }
        }
        .sheet(isPresented: $showAdd) { DhikrEditor { store.addDhikr(text: $0, target: $1) } }
        .sheet(item: $editing) { item in
            DhikrEditor(item: item) { text, target in
                var updated = item
                updated.text = text
                updated.target = target
                store.updateDhikr(updated)
            }
        }
        .sheet(isPresented: $showSettings) { settingsView }
        .sheet(item: $photoTargetEditing) { item in
            PhotoTargetEditor(item: item) { store.updatePhotoTarget(item.id, target: $0) }
        }
        .fileExporter(isPresented: $exportBackup, document: backup, contentType: .json, defaultFilename: "AzkarMuslim-Backup") { result in
            if case .failure(let error) = result { errorMessage = error.localizedDescription }
        }
        .fileImporter(isPresented: $importBackup, allowedContentTypes: [.json]) { result in
            do {
                let url = try result.get()
                let access = url.startAccessingSecurityScopedResource()
                defer { if access { url.stopAccessingSecurityScopedResource() } }
                try store.restoreBackup(Data(contentsOf: url))
            } catch { errorMessage = error.localizedDescription }
        }
        .fullScreenCover(item: $fullScreenPhoto) { item in
            ZStack(alignment: .topTrailing) {
                Color.black.ignoresSafeArea()
                if let image = UIImage(contentsOfFile: store.imageURL(for: item).path) {
                    Image(uiImage: image).resizable().scaledToFit()
                }
                Button { fullScreenPhoto = nil } label: {
                    Image(systemName: "xmark.circle.fill").font(.system(size: 30)).foregroundStyle(.white).padding()
                }
            }
        }
        .alert("إدارة خانات الصور", isPresented: $showCategoryPrompt) {
            TextField("اسم الخانة", text: $categoryName)
            Button("إلغاء", role: .cancel) { editingCategoryID = nil }
            Button("حفظ") {
                if let id = editingCategoryID { store.renameCategory(id, name: categoryName) }
                else { store.addCategory(categoryName) }
                editingCategoryID = nil
            }
        }
        .alert("تنبيه", isPresented: Binding(get: { errorMessage != nil }, set: { if !$0 { errorMessage = nil } })) {
            Button("حسناً", role: .cancel) { errorMessage = nil }
        } message: { Text(errorMessage ?? "") }
    }

    private var header: some View {
        HStack {
            Button { showSettings = true } label: { Image(systemName: "gearshape.fill").foregroundStyle(AzkarTheme.gold).font(.title3) }
            Spacer()
            VStack(spacing: 4) {
                Text("أذكاري المفضلة").font(.system(size: 24, weight: .bold, design: .rounded)).foregroundStyle(.white)
                Text("أذكار المسلم").font(.system(size: 13, weight: .medium)).foregroundStyle(AzkarTheme.gold)
            }
            Spacer()
            Menu {
                Button("تراجع", systemImage: "arrow.uturn.backward") { store.undo() }
                Button("إعادة", systemImage: "arrow.uturn.forward") { store.redo() }
            } label: { Image(systemName: "arrow.uturn.backward.circle").foregroundStyle(AzkarTheme.gold).font(.title2) }
        }.padding(.horizontal, 18).padding(.vertical, 17).background(AzkarTheme.deepGreen)
    }

    private func tab(_ title: String, _ index: Int) -> some View {
        Button { store.selectedTab = index; favoritesOnly = false } label: {
            Text(title).font(.system(size: 15, weight: .bold))
                .foregroundStyle(store.selectedTab == index ? .white : AzkarTheme.deepGreen)
                .frame(maxWidth: .infinity).padding(.vertical, 12)
                .background(store.selectedTab == index ? AzkarTheme.green : .white.opacity(0.8), in: RoundedRectangle(cornerRadius: 12))
        }
    }

    private var writtenView: some View {
        VStack(spacing: 8) {
            HStack {
                Button { showAdd = true } label: { Label("إضافة ذكر", systemImage: "plus") }
                Spacer()
                Button(favoritesOnly ? "كل الأذكار" : "المفضلة", systemImage: favoritesOnly ? "list.bullet" : "star.fill") { favoritesOnly.toggle() }
            }.font(.system(size: 14, weight: .bold)).tint(AzkarTheme.green).padding(.horizontal, 14)
            if shownTexts.isEmpty {
                empty("لا توجد أذكار", "أضف ذكراً جديداً للبدء.")
            } else {
                ScrollView {
                    LazyVStack(spacing: 12) {
                        ForEach(shownTexts) { item in
                            VStack(spacing: 12) {
                                Text(item.text).font(.system(size: 21, weight: .semibold)).foregroundStyle(AzkarTheme.deepGreen)
                                    .multilineTextAlignment(.center).frame(maxWidth: .infinity)
                                Button { store.incrementText(item.id) } label: {
                                    ZStack {
                                        Circle().fill(AzkarTheme.gold).frame(width: 68, height: 68)
                                        Circle().fill(AzkarTheme.deepGreen).frame(width: 58, height: 58)
                                        Circle().fill(Color(red: 1, green: 0.96, blue: 0.87)).frame(width: 49, height: 49)
                                        Text(String(max(0, item.target - item.count))).font(.system(size: 21, weight: .bold)).foregroundStyle(AzkarTheme.deepGreen)
                                    }
                                }
                                HStack {
                                    Text("العدد: \(item.count) / \(item.target)").font(.system(size: 13)).foregroundStyle(.secondary)
                                    Spacer()
                                    Button { store.toggleTextFavorite(item.id) } label: { Image(systemName: item.isFavorite ? "star.fill" : "star").foregroundStyle(AzkarTheme.gold) }
                                    Button { editing = item } label: { Image(systemName: "pencil") }
                                    Button(role: .destructive) { store.deleteDhikr(item.id) } label: { Image(systemName: "trash") }
                                }.tint(AzkarTheme.green)
                            }.padding(15).background(.white.opacity(0.88), in: RoundedRectangle(cornerRadius: 16))
                                .overlay(RoundedRectangle(cornerRadius: 16).stroke(AzkarTheme.gold.opacity(0.6), lineWidth: 1))
                        }
                    }.padding(12)
                }
            }
        }
    }

    private var photosView: some View {
        VStack(spacing: 10) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(store.photoCategories) { category in
                        Button { store.selectedCategoryID = category.id } label: {
                            Text(category.name).font(.system(size: 14, weight: .bold))
                                .foregroundStyle(store.selectedCategoryID == category.id ? .white : AzkarTheme.deepGreen)
                                .padding(.horizontal, 14).padding(.vertical, 9)
                                .background(store.selectedCategoryID == category.id ? AzkarTheme.green : .white, in: Capsule())
                        }.contextMenu {
                            Button("إعادة تسمية", systemImage: "pencil") {
                                editingCategoryID = category.id
                                categoryName = category.name
                                showCategoryPrompt = true
                            }
                            Button("حذف الخانة", systemImage: "trash", role: .destructive) { store.deleteCategory(category.id) }
                        }
                    }
                    Button { editingCategoryID = nil; categoryName = ""; showCategoryPrompt = true } label: {
                        Image(systemName: "folder.badge.plus").padding(10).background(.white, in: Circle())
                    }.tint(AzkarTheme.green)
                }.padding(.horizontal, 12)
            }
            HStack {
                Button(photoFavoritesOnly ? "كل الصور" : "المفضلة") { photoFavoritesOnly.toggle() }
                    .font(.system(size: 13, weight: .bold))
                Spacer()
                PhotosPicker(selection: $selectedPhotos, maxSelectionCount: 100, matching: .images) {
                    Label("إضافة صور", systemImage: "photo.badge.plus").font(.system(size: 14, weight: .bold))
                }.disabled(store.selectedCategoryID == nil)
                Spacer()
                Text("\(shownPhotos.count) صورة").font(.system(size: 13)).foregroundStyle(.secondary)
            }.tint(AzkarTheme.green).padding(.horizontal, 14)
            if store.selectedCategoryID == nil {
                empty("أنشئ خانة للصور", "اضغط علامة المجلد لإضافة أول خانة.")
            } else if shownPhotos.isEmpty {
                empty(photoFavoritesOnly ? "لا توجد صور مفضلة" : "لا توجد صور في هذه الخانة", "يمكنك اختيار عدة صور مرة واحدة.")
            } else {
                ScrollView {
                    LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 12) {
                        ForEach(shownPhotos) { item in
                            VStack(spacing: 8) {
                                if let image = UIImage(contentsOfFile: store.imageURL(for: item).path) {
                                    Image(uiImage: image).resizable().scaledToFit().frame(height: 145)
                                        .onTapGesture { fullScreenPhoto = item }
                                } else { Image(systemName: "photo").frame(height: 145) }
                                Button { store.incrementPhoto(item.id) } label: {
                                    Text("العداد  \(max(0, item.target - item.count))").font(.system(size: 14, weight: .bold))
                                        .foregroundStyle(.white).frame(maxWidth: .infinity).padding(9)
                                        .background(AzkarTheme.green, in: Capsule())
                                }
                                HStack {
                                    Text("\(item.count) / \(item.target)").font(.system(size: 12)).foregroundStyle(.secondary)
                                    Spacer()
                                    Button { store.togglePhotoFavorite(item.id) } label: {
                                        Image(systemName: item.isFavorite ? "star.fill" : "star").foregroundStyle(AzkarTheme.gold)
                                    }
                                    Button { photoTargetEditing = item } label: { Image(systemName: "number").foregroundStyle(AzkarTheme.green) }
                                    Button(role: .destructive) { store.deletePhoto(item.id) } label: { Image(systemName: "trash") }
                                }
                            }.padding(9).background(.white, in: RoundedRectangle(cornerRadius: 14))
                        }
                    }.padding(12)
                }
            }
        }
    }

    private var settingsView: some View {
        NavigationStack {
            Form {
                Section("العداد") { Toggle("إعادة العداد تلقائياً بعد اكتمال العدد", isOn: Binding(get: { store.autoRestart }, set: { store.setAutoRestart($0) })) }
                Section("النسخ الاحتياطي") {
                    Button("إنشاء نسخة احتياطية للبيانات") {
                        if let data = store.backupData() {
                            backup = AzkarBackupDocument(data: data)
                            showSettings = false
                            exportBackup = true
                        }
                    }
                    Button("استعادة نسخة بيانات") { showSettings = false; importBackup = true }
                    Text("تتضمن النسخة الاحتياطية بيانات الأذكار وخانات الصور وملفات الصور المستوردة.")
                        .font(.footnote).foregroundStyle(.secondary)
                }
                Section("خانات الصور") {
                    ForEach(store.photoCategories) { category in
                        HStack {
                            Text(category.name)
                            Spacer()
                            Button { editingCategoryID = category.id; categoryName = category.name; showCategoryPrompt = true } label: { Image(systemName: "pencil") }
                            Button(role: .destructive) { store.deleteCategory(category.id) } label: { Image(systemName: "trash") }
                        }
                    }
                    Button("إضافة خانة جديدة") { editingCategoryID = nil; categoryName = ""; showCategoryPrompt = true }
                }
            }.navigationTitle("الإعدادات").navigationBarTitleDisplayMode(.inline)
                .toolbar { ToolbarItem(placement: .confirmationAction) { Button("تم") { showSettings = false } } }
        }
    }

    private func empty(_ title: String, _ subtitle: String) -> some View {
        VStack(spacing: 9) {
            Text(title).font(.system(size: 21, weight: .bold)).foregroundStyle(AzkarTheme.green)
            Text(subtitle).font(.system(size: 14)).foregroundStyle(.secondary).multilineTextAlignment(.center)
        }.padding(25).frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

private struct DhikrEditor: View {
    @Environment(\.dismiss) private var dismiss
    @State private var text: String
    @State private var target: String
    let onSave: (String, Int) -> Void

    init(item: Dhikr? = nil, onSave: @escaping (String, Int) -> Void) {
        _text = State(initialValue: item?.text ?? "")
        _target = State(initialValue: String(item?.target ?? 33))
        self.onSave = onSave
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("الذكر") {
                    TextField("اكتب الذكر هنا", text: $text, axis: .vertical)
                        .lineLimit(3...6).multilineTextAlignment(.trailing)
                }
                Section("عدد التكرارات") { TextField("العدد", text: $target).keyboardType(.numberPad) }
            }
            .navigationTitle("إضافة أو تعديل ذكر").navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("إلغاء") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("حفظ") {
                        if let number = Int(target), number > 0, !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                            onSave(text, number)
                            dismiss()
                        }
                    }
                }
            }
        }
    }
}


private struct PhotoTargetEditor: View {
    @Environment(\.dismiss) private var dismiss
    @State private var target: String
    let onSave: (Int) -> Void

    init(item: PhotoDhikr, onSave: @escaping (Int) -> Void) {
        _target = State(initialValue: String(item.target))
        self.onSave = onSave
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("عدد التكرارات") {
                    TextField("العدد", text: $target).keyboardType(.numberPad)
                }
            }
            .navigationTitle("تعديل عدد الصورة")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("إلغاء") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("حفظ") {
                        if let value = Int(target), value > 0 {
                            onSave(value)
                            dismiss()
                        }
                    }
                    .disabled((Int(target) ?? 0) <= 0)
                }
            }
        }
    }
}
