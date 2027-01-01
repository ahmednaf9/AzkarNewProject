import SwiftUI

struct ContentView: View {
    @EnvironmentObject private var store: AzkarStore

    var body: some View {
        VStack(spacing: 0) {
            header

            Picker("القسم", selection: $store.selectedTab) {
                Text("الأذكار المكتوبة").tag(0)
                Text("أذكار الصور").tag(1)
            }
            .pickerStyle(.segmented)
            .padding()

            Group {
                if store.selectedTab == 0 {
                    emptyState(
                        title: "الأذكار المكتوبة",
                        subtitle: "سيتم نقل قائمة الأذكار والعدادات من الإصدار المعتمد."
                    )
                } else {
                    emptyState(
                        title: "أذكار الصور",
                        subtitle: "سيتم نقل الصور والخانات التي ينشئها المستخدم."
                    )
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .background(AzkarTheme.background.ignoresSafeArea())
        .onAppear {
            store.loadInitialState()
        }
    }

    private var header: some View {
        VStack(spacing: 6) {
            Text("أذكاري المفضلة")
                .font(.system(size: 25, weight: .bold, design: .rounded))
                .foregroundStyle(.white)
            Text("أذكار المسلم")
                .font(.system(size: 14, weight: .medium))
                .foregroundStyle(AzkarTheme.gold)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 22)
        .background(AzkarTheme.deepGreen)
    }

    private func emptyState(title: String, subtitle: String) -> some View {
        VStack(spacing: 10) {
            Text(title)
                .font(.system(size: 21, weight: .bold))
                .foregroundStyle(AzkarTheme.green)
            Text(subtitle)
                .font(.system(size: 15))
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
        }
        .padding(24)
    }
}
