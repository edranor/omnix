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

class DocumentPickerCoordinator: NSObject, UIDocumentPickerDelegate {
    weak var viewController: UIViewController?
    
    private enum PickerMode {
        case importCsv
        case bulkImportFolder
        case bulkImportFiles
        case restoreDb
        case exportFile(URL)
    }
    
    private var currentMode: PickerMode?
    
    func presentImportPicker() {
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.15) { [weak self] in
            guard let self = self, let vc = self.viewController else { return }
            self.currentMode = .importCsv
            let picker = UIDocumentPickerViewController(
                forOpeningContentTypes: [.commaSeparatedText, .plainText],
                asCopy: true
            )
            picker.allowsMultipleSelection = true
            picker.delegate = self
            picker.modalPresentationStyle = .formSheet
            vc.present(picker, animated: true)
        }
    }
    
    func presentBulkImagePicker() {
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.15) { [weak self] in
            guard let self = self, let vc = self.viewController else { return }
            let alert = UIAlertController(
                title: "Bulk Import Images",
                message: "How would you like to select your images?",
                preferredStyle: .alert
            )
            alert.addAction(UIAlertAction(title: "Select Entire Folder", style: .default) { [weak self] _ in
                self?.presentBulkFolderPicker()
            })
            alert.addAction(UIAlertAction(title: "Select Image Files", style: .default) { [weak self] _ in
                self?.presentBulkFilesPicker()
            })
            alert.addAction(UIAlertAction(title: "Cancel", style: .cancel, handler: nil))
            vc.present(alert, animated: true)
        }
    }

    func presentBulkFolderPicker() {
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.1) { [weak self] in
            guard let self = self, let vc = self.viewController else { return }
            self.currentMode = .bulkImportFolder
            let picker = UIDocumentPickerViewController(
                forOpeningContentTypes: [.folder],
                asCopy: false
            )
            picker.allowsMultipleSelection = false
            picker.delegate = self
            picker.modalPresentationStyle = .formSheet
            vc.present(picker, animated: true)
        }
    }

    func presentBulkFilesPicker() {
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.1) { [weak self] in
            guard let self = self, let vc = self.viewController else { return }
            self.currentMode = .bulkImportFiles
            let picker = UIDocumentPickerViewController(
                forOpeningContentTypes: [.image],
                asCopy: false
            )
            picker.allowsMultipleSelection = true
            picker.delegate = self
            picker.modalPresentationStyle = .formSheet
            vc.present(picker, animated: true)
        }
    }
    
    func presentRestorePicker() {
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.15) { [weak self] in
            guard let self = self, let vc = self.viewController else { return }
            self.currentMode = .restoreDb
            let picker = UIDocumentPickerViewController(
                forOpeningContentTypes: [.database, .data],
                asCopy: true
            )
            picker.allowsMultipleSelection = false
            picker.delegate = self
            picker.modalPresentationStyle = .formSheet
            vc.present(picker, animated: true)
        }
    }
    
    func presentExportPicker(content: String, fileName: String) {
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.15) { [weak self] in
            guard let self = self, let vc = self.viewController else { return }
            let tempURL = FileManager.default.temporaryDirectory.appendingPathComponent(fileName)
            do {
                try content.write(to: tempURL, atomically: true, encoding: .utf8)
                self.currentMode = .exportFile(tempURL)
                let picker = UIDocumentPickerViewController(forExporting: [tempURL], asCopy: true)
                picker.delegate = self
                picker.modalPresentationStyle = .formSheet
                vc.present(picker, animated: true)
            } catch {
                print("[Omnix] Failed to write export file: \(error.localizedDescription)")
            }
        }
    }
    
    func presentBackupPicker() {
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.15) { [weak self] in
            guard let self = self, let vc = self.viewController else { return }
            MainViewControllerKt.checkpointDatabase()
            let formatter = DateFormatter()
            formatter.dateFormat = "yyyyMMdd.HHmmssSSS"
            let timestamp = formatter.string(from: Date())
            let backupFileName = "omnix_backup_\(timestamp).db"
            let sourceURL = URL(fileURLWithPath: MainViewControllerKt.getDatabasePath())
            let tempBackupURL = FileManager.default.temporaryDirectory.appendingPathComponent(backupFileName)
            
            do {
                if FileManager.default.fileExists(atPath: tempBackupURL.path) {
                    try FileManager.default.removeItem(at: tempBackupURL)
                }
                try FileManager.default.copyItem(at: sourceURL, to: tempBackupURL)
                self.currentMode = .exportFile(tempBackupURL)
                let picker = UIDocumentPickerViewController(forExporting: [tempBackupURL], asCopy: true)
                picker.delegate = self
                picker.modalPresentationStyle = .formSheet
                vc.present(picker, animated: true)
            } catch {
                print("[Omnix] Failed to prepare database backup: \(error.localizedDescription)")
            }
        }
    }
    
    func documentPicker(_ controller: UIDocumentPickerViewController, didPickDocumentsAt urls: [URL]) {
        guard let mode = currentMode else { return }
        switch mode {
        case .importCsv:
            for url in urls {
                let fileName = url.lastPathComponent
                var fileContent: String?
                if let str = try? String(contentsOf: url, encoding: .utf8) {
                    fileContent = str
                } else if let data = try? Data(contentsOf: url),
                          let latin1 = String(data: data, encoding: .isoLatin1) {
                    fileContent = latin1
                }

                guard let content = fileContent else {
                    let alert = UIAlertController(title: "Import Error", message: "Failed to read \(fileName). Unable to determine file text encoding.", preferredStyle: .alert)
                    alert.addAction(UIAlertAction(title: "OK", style: .default, handler: nil))
                    self.viewController?.present(alert, animated: true)
                    continue
                }

                print("[Omnix] Successfully read \(fileName) (length: \(content.count))")
                MainViewControllerKt.processImportedCsv(fileName: fileName, content: content, customScriptId: nil) { [weak self] count, errors in
                    let itemsCount = Int(count)
                    let title = itemsCount > 0 ? "Import Succeeded" : "Import Result"
                    let msg: String
                    if itemsCount > 0 {
                        msg = "Successfully imported \(itemsCount) items from \(fileName)."
                    } else if !errors.isEmpty {
                        msg = "Failed to import items from \(fileName):\n\n" + errors.joined(separator: "\n")
                    } else {
                        msg = "No items found in \(fileName). Please ensure the file is a valid Colnect or Omnix export."
                    }
                    let alert = UIAlertController(title: title, message: msg, preferredStyle: .alert)
                    alert.addAction(UIAlertAction(title: "OK", style: .default, handler: nil))
                    self?.viewController?.present(alert, animated: true)
                }
            }
        case .bulkImportFolder:
            guard let folderUrl = urls.first else {
                currentMode = nil
                return
            }
            let (paths, tempDir) = self.collectImagePathsFromFolder(folderUrl)
            self.handleDiscoveredImages(paths: paths, tempDir: tempDir)
        case .bulkImportFiles:
            let (paths, tempDir) = self.collectImagePathsFromUrls(urls)
            self.handleDiscoveredImages(paths: paths, tempDir: tempDir)
        case .restoreDb:
            if let url = urls.first {
                handleDatabaseRestore(url: url)
            }
        case .exportFile(let tempURL):
            print("[Omnix] File export completed successfully.")
            try? FileManager.default.removeItem(at: tempURL)
        }
        currentMode = nil
    }
    
    func documentPickerWasCancelled(_ controller: UIDocumentPickerViewController) {
        if case .exportFile(let tempURL) = currentMode {
            try? FileManager.default.removeItem(at: tempURL)
        }
        currentMode = nil
    }
    
    private func handleDatabaseRestore(url: URL) {
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            do {
                let data = try Data(contentsOf: url)
                
                MainViewControllerKt.closeDatabase()
                
                let dbURL = URL(fileURLWithPath: MainViewControllerKt.getDatabasePath())
                let walURL = URL(fileURLWithPath: dbURL.path + "-wal")
                let shmURL = URL(fileURLWithPath: dbURL.path + "-shm")
                
                if FileManager.default.fileExists(atPath: dbURL.path) { try? FileManager.default.removeItem(at: dbURL) }
                if FileManager.default.fileExists(atPath: walURL.path) { try? FileManager.default.removeItem(at: walURL) }
                if FileManager.default.fileExists(atPath: shmURL.path) { try? FileManager.default.removeItem(at: shmURL) }
                
                try data.write(to: dbURL, options: .atomic)
                let attributes: [FileAttributeKey: Any] = [.posixPermissions: 0o644]
                try? FileManager.default.setAttributes(attributes, ofItemAtPath: dbURL.path)
                
                print("[Omnix] Database restored successfully.")
                
                DispatchQueue.main.async {
                    let alert = UIAlertController(
                        title: "Restore Complete",
                        message: "Database restored successfully. Please completely close and restart the app to see the changes.",
                        preferredStyle: .alert
                    )
                    alert.addAction(UIAlertAction(title: "OK", style: .default, handler: nil))
                    self?.viewController?.present(alert, animated: true)
                }
            } catch {
                print("[Omnix] Error restoring database: \(error.localizedDescription)")
            }
        }
    }

    private func collectImagePathsFromFolder(_ folderUrl: URL) -> ([String], URL?) {
        let scoped = folderUrl.startAccessingSecurityScopedResource()
        defer {
            if scoped { folderUrl.stopAccessingSecurityScopedResource() }
        }

        let tempDir = FileManager.default.temporaryDirectory.appendingPathComponent("bulk_import_\(UUID().uuidString)")
        try? FileManager.default.createDirectory(at: tempDir, withIntermediateDirectories: true)

        var imagePaths: [String] = []
        let validExtensions = Set(["jpg", "jpeg", "png", "webp"])
        let fileManager = FileManager.default

        if let enumerator = fileManager.enumerator(at: folderUrl, includingPropertiesForKeys: [.isRegularFileKey], options: [.skipsHiddenFiles]) {
            for case let fileURL as URL in enumerator {
                if validExtensions.contains(fileURL.pathExtension.lowercased()) {
                    let destURL = tempDir.appendingPathComponent(fileURL.lastPathComponent)
                    if (try? fileManager.copyItem(at: fileURL, to: destURL)) != nil {
                        imagePaths.append(destURL.path)
                    }
                }
            }
        }
        return (imagePaths, tempDir)
    }

    private func collectImagePathsFromUrls(_ urls: [URL]) -> ([String], URL?) {
        let tempDir = FileManager.default.temporaryDirectory.appendingPathComponent("bulk_import_\(UUID().uuidString)")
        try? FileManager.default.createDirectory(at: tempDir, withIntermediateDirectories: true)

        var imagePaths: [String] = []
        let validExtensions = Set(["jpg", "jpeg", "png", "webp"])
        let fileManager = FileManager.default

        for url in urls {
            let scoped = url.startAccessingSecurityScopedResource()
            if validExtensions.contains(url.pathExtension.lowercased()) {
                let destURL = tempDir.appendingPathComponent(url.lastPathComponent)
                if (try? fileManager.copyItem(at: url, to: destURL)) != nil {
                    imagePaths.append(destURL.path)
                }
            }
            if scoped { url.stopAccessingSecurityScopedResource() }
        }
        return (imagePaths, tempDir)
    }

    private func handleDiscoveredImages(paths: [String], tempDir: URL?) {
        guard !paths.isEmpty else {
            if let td = tempDir { try? FileManager.default.removeItem(at: td) }
            let alert = UIAlertController(
                title: "No Images Found",
                message: "No supported image files (.jpg, .jpeg, .png, .webp) were found in the selected location.",
                preferredStyle: .alert
            )
            alert.addAction(UIAlertAction(title: "OK", style: .default, handler: nil))
            self.viewController?.present(alert, animated: true)
            return
        }

        let alert = UIAlertController(
            title: "Bulk Import Images",
            message: "Found \(paths.count) image\(paths.count == 1 ? "" : "s") to import. How would you like to handle existing images?",
            preferredStyle: .alert
        )
        alert.addAction(UIAlertAction(title: "Skip Duplicates", style: .default) { [weak self] _ in
            self?.startBulkImport(paths: paths, tempDir: tempDir, replaceExisting: false)
        })
        alert.addAction(UIAlertAction(title: "Overwrite Existing", style: .destructive) { [weak self] _ in
            self?.startBulkImport(paths: paths, tempDir: tempDir, replaceExisting: true)
        })
        alert.addAction(UIAlertAction(title: "Cancel", style: .cancel) { _ in
            if let td = tempDir { try? FileManager.default.removeItem(at: td) }
        })
        self.viewController?.present(alert, animated: true)
    }

    private func startBulkImport(paths: [String], tempDir: URL?, replaceExisting: Bool) {
        guard let vc = self.viewController else { return }

        let progressAlert = UIAlertController(
            title: "Importing Images",
            message: "Processing 1 of \(paths.count)...",
            preferredStyle: .alert
        )
        vc.present(progressAlert, animated: true)

        MainViewControllerKt.processBulkImageFiles(
            filePaths: paths,
            replaceExisting: replaceExisting,
            onProgress: { current, total, fileName in
                progressAlert.message = "Processing \(current) of \(total)...\n\(fileName)"
            },
            onComplete: { imported, updated, skipped, unmatched, failed in
                if let td = tempDir { try? FileManager.default.removeItem(at: td) }

                progressAlert.dismiss(animated: true) {
                    let imp = Int(truncating: imported)
                    let upd = Int(truncating: updated)
                    let skp = Int(truncating: skipped)
                    let unm = Int(truncating: unmatched)
                    let fl = Int(truncating: failed)

                    var details = [String]()
                    if imp > 0 { details.append("• \(imp) new image\(imp == 1 ? "" : "s") imported") }
                    if upd > 0 { details.append("• \(upd) image\(upd == 1 ? "" : "s") updated") }
                    if skp > 0 { details.append("• \(skp) duplicate\(skp == 1 ? "" : "s") skipped") }
                    if unm > 0 { details.append("• \(unm) unmatched (item not found in catalog)") }
                    if fl > 0 { details.append("• \(fl) failed to process") }

                    let summary = details.isEmpty ? "No images were processed." : details.joined(separator: "\n")
                    let title = (imp > 0 || upd > 0) ? "Bulk Import Succeeded" : "Bulk Import Result"

                    let resultAlert = UIAlertController(title: title, message: summary, preferredStyle: .alert)
                    resultAlert.addAction(UIAlertAction(title: "OK", style: .default, handler: nil))
                    vc.present(resultAlert, animated: true)
                }
            }
        )
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeCoordinator() -> DocumentPickerCoordinator {
        DocumentPickerCoordinator()
    }

    func makeUIViewController(context: Context) -> UIViewController {
        let coordinator = context.coordinator
        let vc = MainViewControllerKt.MainViewController(
            onImportRequested: {
                coordinator.presentImportPicker()
                return KotlinBoolean(value: true)
            },
            onBulkImageImportRequested: {
                coordinator.presentBulkImagePicker()
            },
            onExportRequested: { content, fileName in
                coordinator.presentExportPicker(content: content, fileName: fileName)
            },
            onBackupRequested: {
                coordinator.presentBackupPicker()
            },
            onRestoreRequested: {
                coordinator.presentRestorePicker()
            }
        )
        coordinator.viewController = vc
        return vc
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {
        context.coordinator.viewController = uiViewController
    }
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
    }
}
