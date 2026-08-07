import UIKit
import SwiftUI
import Shared
import UniformTypeIdentifiers

struct ComposeView: UIViewControllerRepresentable {
    var onImportRequested: () -> Void

    func makeUIViewController(context: Self.Context) -> UIViewController {
        MainViewControllerKt.MainViewController(onImportRequested: onImportRequested)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}

struct ContentView: View {
    @State private var showFileImporter = false

    var body: some View {
        ComposeView(
            onImportRequested: {
                showFileImporter = true
            }
        )
        .ignoresSafeArea()
        .fileImporter(
            isPresented: $showFileImporter,
            allowedContentTypes: [UTType.commaSeparatedText, UTType.plainText],
            allowsMultipleSelection: true
        ) { result in
            switch result {
            case .success(let urls):
                for url in urls {
                    guard url.startAccessingSecurityScopedResource() else { continue }
                    defer { url.stopAccessingSecurityScopedResource() }
                    
                    do {
                        let content = try String(contentsOf: url)
                        let fileName = url.lastPathComponent
                        print("Successfully read \(fileName) (length: \(content.count))")
                        MainViewControllerKt.processImportedCsv(fileName: fileName, content: content)
                    } catch {
                        print("Error reading file: \(error.localizedDescription)")
                    }
                }
            case .failure(let error):
                print("File import failed: \(error.localizedDescription)")
            }
        }
    }
}
