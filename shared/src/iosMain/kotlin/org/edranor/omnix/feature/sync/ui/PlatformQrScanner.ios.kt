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

package org.edranor.omnix.feature.sync.ui

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import org.edranor.omnix.core.logging.OmnixLogger
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusDenied
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVAuthorizationStatusRestricted
import platform.AVFoundation.AVCaptureConnection
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureMetadataOutput
import platform.AVFoundation.AVCaptureMetadataOutputObjectsDelegateProtocol
import platform.AVFoundation.AVCaptureOutput
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVMetadataMachineReadableCodeObject
import platform.AVFoundation.AVMetadataObjectTypeQRCode
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.Foundation.NSURL
import platform.UIKit.UIAction
import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertActionStyleCancel
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertController
import platform.UIKit.UIAlertControllerStyleAlert
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIButton
import platform.UIKit.UIButtonTypeSystem
import platform.UIKit.UIColor
import platform.UIKit.UIControlEventTouchUpInside
import platform.UIKit.UIControlStateNormal
import platform.UIKit.UIFont
import platform.UIKit.UILabel
import platform.UIKit.UIModalPresentationFullScreen
import platform.UIKit.UITextAlignmentCenter
import platform.UIKit.UIView
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * iOS implementation of [PlatformQrScanner] utilizing AVFoundation and AVCaptureSession.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual object PlatformQrScanner {
    actual val isSupported: Boolean = true

    /**
     * Presents the native AVCapture camera view controller to scan a QR code.
     */
    actual fun startScan(
        onScanned: (String) -> Unit,
        onDismiss: () -> Unit,
    ) {
        val authStatus = AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)
        when (authStatus) {
            AVAuthorizationStatusAuthorized -> {
                presentScanner(onScanned, onDismiss)
            }
            AVAuthorizationStatusNotDetermined -> {
                AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
                    dispatch_async(dispatch_get_main_queue()) {
                        if (granted) {
                            presentScanner(onScanned, onDismiss)
                        } else {
                            onDismiss()
                        }
                    }
                }
            }
            AVAuthorizationStatusDenied, AVAuthorizationStatusRestricted -> {
                showPermissionAlert(onDismiss)
            }
            else -> onDismiss()
        }
    }

    private fun presentScanner(
        onScanned: (String) -> Unit,
        onDismiss: () -> Unit,
    ) {
        val topVc = getTopViewController()
        if (topVc == null) {
            OmnixLogger.e("PlatformQrScanner", "Could not locate root UIViewController")
            onDismiss()
            return
        }

        val device = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo)
        if (device == null) {
            val alert =
                UIAlertController.alertControllerWithTitle(
                    title = "Camera Unavailable",
                    message = "A video camera could not be found on this device or simulator.",
                    preferredStyle = UIAlertControllerStyleAlert,
                )
            alert.addAction(UIAlertAction.actionWithTitle("OK", UIAlertActionStyleDefault) { onDismiss() })
            topVc.presentViewController(alert, animated = true, completion = null)
            return
        }

        val scannerVc = QrScannerViewController(onScanned = onScanned, onDismiss = onDismiss)
        scannerVc.modalPresentationStyle = UIModalPresentationFullScreen
        topVc.presentViewController(scannerVc, animated = true, completion = null)
    }

    private fun showPermissionAlert(onDismiss: () -> Unit) {
        val topVc = getTopViewController() ?: return
        val alert =
            UIAlertController.alertControllerWithTitle(
                title = "Camera Permission Required",
                message = "Omnix needs access to your camera to scan desktop QR codes for pairing. Please enable Camera permissions in Settings.",
                preferredStyle = UIAlertControllerStyleAlert,
            )
        alert.addAction(UIAlertAction.actionWithTitle("Cancel", UIAlertActionStyleCancel) { onDismiss() })
        alert.addAction(
            UIAlertAction.actionWithTitle("Open Settings", UIAlertActionStyleDefault) {
                val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString)
                if (url != null) {
                    UIApplication.sharedApplication.openURL(url)
                }
                onDismiss()
            },
        )
        topVc.presentViewController(alert, animated = true, completion = null)
    }

    private fun getTopViewController(base: UIViewController? = null): UIViewController? {
        val root =
            base ?: (
                UIApplication.sharedApplication.keyWindow
                    ?: (UIApplication.sharedApplication.windows.firstOrNull() as? UIWindow)
            )?.rootViewController
                ?: return null

        if (root.presentedViewController != null) {
            return getTopViewController(root.presentedViewController)
        }
        return root
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class QrScannerViewController(
    private val onScanned: (String) -> Unit,
    private val onDismiss: () -> Unit,
) : UIViewController(nibName = null, bundle = null) {
    private var captureSession: AVCaptureSession? = null
    private var previewLayer: AVCaptureVideoPreviewLayer? = null
    private var isDisposed = false

    override fun viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = UIColor.blackColor

        setupCaptureSession()
        setupOverlay()
    }

    override fun viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        previewLayer?.frame = view.layer.bounds
    }

    override fun viewWillAppear(animated: Boolean) {
        super.viewWillAppear(animated)
        if (captureSession?.running == false) {
            dispatch_async(dispatch_get_main_queue()) {
                captureSession?.startRunning()
            }
        }
    }

    override fun viewWillDisappear(animated: Boolean) {
        super.viewWillDisappear(animated)
        if (captureSession?.running == true) {
            captureSession?.stopRunning()
        }
    }

    private fun setupCaptureSession() {
        val device = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo) ?: return
        val session = AVCaptureSession()
        captureSession = session

        val input = AVCaptureDeviceInput.deviceInputWithDevice(device, null) ?: return
        if (session.canAddInput(input)) {
            session.addInput(input)
        }

        val metadataOutput = AVCaptureMetadataOutput()
        if (session.canAddOutput(metadataOutput)) {
            session.addOutput(metadataOutput)

            val delegate =
                object : NSObject(), AVCaptureMetadataOutputObjectsDelegateProtocol {
                    override fun captureOutput(
                        output: AVCaptureOutput,
                        didOutputMetadataObjects: List<*>,
                        fromConnection: AVCaptureConnection,
                    ) {
                        if (isDisposed) return
                        val codeObject = didOutputMetadataObjects.firstOrNull() as? AVMetadataMachineReadableCodeObject ?: return
                        val stringVal = codeObject.stringValue ?: return
                        if (stringVal.isNotBlank()) {
                            isDisposed = true
                            tearDown()
                            dismissViewControllerAnimated(true) {
                                onScanned(stringVal)
                            }
                        }
                    }
                }
            metadataOutput.setMetadataObjectsDelegate(delegate, dispatch_get_main_queue())
            metadataOutput.metadataObjectTypes = listOf(AVMetadataObjectTypeQRCode)
        }

        val preview = AVCaptureVideoPreviewLayer(session = session)
        preview.videoGravity = AVLayerVideoGravityResizeAspectFill
        preview.frame = view.layer.bounds
        view.layer.addSublayer(preview)
        previewLayer = preview
    }

    private fun setupOverlay() {
        // Title label at top
        val titleLabel = UILabel()
        titleLabel.text = "Scan Desktop QR Code"
        titleLabel.textColor = UIColor.whiteColor
        titleLabel.textAlignment = UITextAlignmentCenter
        titleLabel.font = UIFont.boldSystemFontOfSize(18.0)
        titleLabel.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(titleLabel)

        // Close / Cancel Button
        val cancelButton = UIButton.buttonWithType(UIButtonTypeSystem)
        cancelButton.setTitle("Cancel", forState = UIControlStateNormal)
        cancelButton.setTitleColor(UIColor.whiteColor, forState = UIControlStateNormal)
        cancelButton.titleLabel?.font = UIFont.systemFontOfSize(17.0)
        cancelButton.translatesAutoresizingMaskIntoConstraints = false
        cancelButton.addAction(
            UIAction.actionWithHandler {
                tearDown()
                dismissViewControllerAnimated(true) { onDismiss() }
            },
            forControlEvents = UIControlEventTouchUpInside,
        )
        view.addSubview(cancelButton)

        // Subtitle instructions
        val subtitleLabel = UILabel()
        subtitleLabel.text = "Point camera at the QR code displayed on your Omnix desktop"
        subtitleLabel.textColor = UIColor.lightGrayColor
        subtitleLabel.textAlignment = UITextAlignmentCenter
        subtitleLabel.font = UIFont.systemFontOfSize(15.0)
        subtitleLabel.numberOfLines = 2
        subtitleLabel.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(subtitleLabel)

        // Reticle box in center
        val reticleView = UIView()
        reticleView.layer.borderColor = UIColor.whiteColor.CGColor
        reticleView.layer.borderWidth = 2.0
        reticleView.layer.cornerRadius = 16.0
        reticleView.backgroundColor = UIColor.clearColor
        reticleView.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(reticleView)

        // Safe area constraints
        val guide = view.safeAreaLayoutGuide

        cancelButton.topAnchor.constraintEqualToAnchor(guide.topAnchor, constant = 16.0).active = true
        cancelButton.trailingAnchor.constraintEqualToAnchor(guide.trailingAnchor, constant = -20.0).active = true

        titleLabel.centerYAnchor.constraintEqualToAnchor(cancelButton.centerYAnchor).active = true
        titleLabel.centerXAnchor.constraintEqualToAnchor(view.centerXAnchor).active = true

        reticleView.centerXAnchor.constraintEqualToAnchor(view.centerXAnchor).active = true
        reticleView.centerYAnchor.constraintEqualToAnchor(view.centerYAnchor, constant = -20.0).active = true
        reticleView.widthAnchor.constraintEqualToConstant(280.0).active = true
        reticleView.heightAnchor.constraintEqualToConstant(280.0).active = true

        subtitleLabel.topAnchor.constraintEqualToAnchor(reticleView.bottomAnchor, constant = 28.0).active = true
        subtitleLabel.leadingAnchor.constraintEqualToAnchor(view.leadingAnchor, constant = 32.0).active = true
        subtitleLabel.trailingAnchor.constraintEqualToAnchor(view.trailingAnchor, constant = -32.0).active = true
    }

    private fun tearDown() {
        if (captureSession?.running == true) {
            captureSession?.stopRunning()
        }
        captureSession = null
        previewLayer?.removeFromSuperlayer()
        previewLayer = null
    }
}
