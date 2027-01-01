import SwiftUI

@main
struct AzkarMuslimApp: App {
    @StateObject private var store = AzkarStore()

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(store)
                .environment(\.layoutDirection, .rightToLeft)
                .preferredColorScheme(.light)
        }
    }
}
