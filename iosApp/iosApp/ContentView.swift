/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

import UIKit
import SwiftUI
import Shared
import UniformTypeIdentifiers
import Foundation

struct ExportDocument: FileDocument {
    static var readableContentTypes: [UTType] { [.commaSeparatedText, .plainText, .json] }

    var text: String

    init(initialText: String = "") {
        text = initialText
    }

    init(configuration: ReadConfiguration) throws {
        if let data = configuration.file.regularFileContents,
           let string = String(data: data, encoding: .utf8) {
            text = string
        } else {
            throw CocoaError(.fileReadCorruptFile)
        }
    }

    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        let data = text.data(using: .utf8)!
        return .init(regularFileWithContents: data)
    }
}

struct DatabaseDocument: FileDocument {
    static var readableContentTypes: [UTType] { [.database, .data] }
    var fileURL: URL

    init(url: URL) {
        self.fileURL = url
    }

    init(configuration: ReadConfiguration) throws {
        throw CocoaError(.fileReadUnsupportedScheme)
    }

    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        let data = try Data(contentsOf: fileURL)
        return .init(regularFileWithContents: data)
    }
}

struct ComposeView: UIViewControllerRepresentable {
    var onImportRequested: () -> Void
    var onExportRequested: (String, String) -> Void
    var onBackupRequested: () -> Void
    var onRestoreRequested: () -> Void

    func makeUIViewController(context: Self.Context) -> UIViewController {
        MainViewControllerKt.MainViewController(
            onImportRequested: {
                self.onImportRequested()
                return KotlinBoolean(value: true)
            },
            onExportRequested: { content, fileName in
                self.onExportRequested(content, fileName)
            },
            onBackupRequested: {
                self.onBackupRequested()
            },
            onRestoreRequested: {
                self.onRestoreRequested()
            }
        )
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}

struct ContentView: View {
    @State private var showFileImporter = false
    @State private var showFileExporter = false
    @State private var exportDocument = ExportDocument(initialText: "")
    @State private var exportFileName = "export.csv"
    
    @State private var showBackupExporter = false
    @State private var backupFileName = "timbrix_backup.db"
    @State private var showRestoreImporter = false

    var body: some View {
        ComposeView(
            onImportRequested: {
                showFileImporter = true
            },
            onExportRequested: { content, fileName in
                exportDocument = ExportDocument(initialText: content)
                exportFileName = fileName
                // Workaround for SwiftUI bug: delay presenting the sheet so the State update settles
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.1) {
                    showFileExporter = true
                }
            },
            onBackupRequested: {
                MainViewControllerKt.checkpointDatabase()
                let formatter = DateFormatter()
                formatter.dateFormat = "yyyyMMdd.HHmmssSSS"
                let timestamp = formatter.string(from: Date())
                backupFileName = "timbrix_backup_\(timestamp).db"
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.1) {
                    showBackupExporter = true
                }
            },
            onRestoreRequested: {
                showRestoreImporter = true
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
        .fileDialogDefaultDirectory(FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first)
        .fileExporter(
            isPresented: $showFileExporter,
            document: exportDocument,
            contentType: .commaSeparatedText,
            defaultFilename: exportFileName
        ) { result in
            switch result {
            case .success(let url):
                print("Exported successfully to \(url)")
            case .failure(let error):
                print("Export failed: \(error.localizedDescription)")
            }
        }
        .fileDialogDefaultDirectory(FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first)
        .fileExporter(
            isPresented: $showBackupExporter,
            document: DatabaseDocument(url: URL(fileURLWithPath: MainViewControllerKt.getDatabasePath())),
            contentType: .database,
            defaultFilename: backupFileName
        ) { result in
            switch result {
            case .success(let url):
                print("Backed up successfully to \(url)")
            case .failure(let error):
                print("Backup failed: \(error.localizedDescription)")
            }
        }
        .fileDialogDefaultDirectory(FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first)
        .fileImporter(
            isPresented: $showRestoreImporter,
            allowedContentTypes: [.database, .data],
            allowsMultipleSelection: false
        ) { result in
            switch result {
            case .success(let urls):
                if let url = urls.first {
                    let secured = url.startAccessingSecurityScopedResource()
                    
                    DispatchQueue.global(qos: .userInitiated).async {
                        defer {
                            if secured {
                                url.stopAccessingSecurityScopedResource()
                            }
                        }
                        
                        var coordinatorError: NSError?
                        NSFileCoordinator().coordinate(readingItemAt: url, options: .withoutChanges, error: &coordinatorError) { readURL in
                            do {
                                // 1. Read the data FIRST using the coordinated URL
                                let data = try Data(contentsOf: readURL)
                                
                                // 2. Tell SQLite to close its connection
                                MainViewControllerKt.closeDatabase()
                                
                                let dbURL = URL(fileURLWithPath: MainViewControllerKt.getDatabasePath())
                                let walURL = URL(fileURLWithPath: dbURL.path + "-wal")
                                let shmURL = URL(fileURLWithPath: dbURL.path + "-shm")
                                
                                // 3. Remove existing database and WAL files safely
                                if FileManager.default.fileExists(atPath: dbURL.path) { try? FileManager.default.removeItem(at: dbURL) }
                                if FileManager.default.fileExists(atPath: walURL.path) { try? FileManager.default.removeItem(at: walURL) }
                                if FileManager.default.fileExists(atPath: shmURL.path) { try? FileManager.default.removeItem(at: shmURL) }
                                
                                // 4. Write the new database file
                                try data.write(to: dbURL, options: .atomic)
                                
                                // 5. Ensure the copied file has read-write permissions (0o644)
                                let attributes: [FileAttributeKey: Any] = [.posixPermissions: 0o644]
                                try? FileManager.default.setAttributes(attributes, ofItemAtPath: dbURL.path)
                                
                                print("Restored successfully. Please restart the app.")
                                
                                // Let the user know they must restart the app
                                DispatchQueue.main.async {
                                    let alert = UIAlertController(title: "Restore Complete", message: "Database restored successfully. Please completely close and restart the app to see the changes.", preferredStyle: .alert)
                                    alert.addAction(UIAlertAction(title: "OK", style: .default, handler: nil))
                                    if let windowScene = UIApplication.shared.connectedScenes.first as? UIWindowScene,
                                       let rootViewController = windowScene.windows.first(where: { $0.isKeyWindow })?.rootViewController {
                                        rootViewController.present(alert, animated: true, completion: nil)
                                    }
                                }
                            } catch {
                                print("Error restoring database: \(error.localizedDescription)")
                            }
                        }
                        
                        if let error = coordinatorError {
                            print("Restore failed due to coordinator error: \(error.localizedDescription)")
                        }
                    }
                }
            case .failure(let error):
                print("Restore failed: \(error.localizedDescription)")
            }
        }
        .fileDialogDefaultDirectory(FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first)
        .onAppear {
            if let documentsURL = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first {
                let dummyFileURL = documentsURL.appendingPathComponent("WelcomeToTimbrix.txt")
                if !FileManager.default.fileExists(atPath: dummyFileURL.path) {
                    try? "This folder is used to store your database backups and exported CSV files from Timbrix.".write(to: dummyFileURL, atomically: true, encoding: .utf8)
                }
            }
        }
    }
}
