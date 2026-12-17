import AVFoundation
import CoreGraphics
import Foundation

struct VideoSpec {
    let filename: String
    let title: String
    let bgHex: (CGFloat, CGFloat, CGFloat)
    let accentHex: (CGFloat, CGFloat, CGFloat)
    let isVertical: Bool
}

let outDir = URL(fileURLWithPath: "/Users/yazir/Desktop/SRP2/kids-os/aosp-overlay/packages/apps/KidVeo/src/main/res/raw")
try FileManager.default.createDirectory(at: outDir, withIntermediateDirectories: true)

let specs = [
    VideoSpec(filename: "vid_solar_system.mp4", title: "Solar System Tour", bgHex: (0.08, 0.13, 0.25), accentHex: (0.97, 0.72, 0.19), isVertical: false),
    VideoSpec(filename: "vid_pizza_fractions.mp4", title: "Pizza Fractions", bgHex: (0.17, 0.60, 0.95), accentHex: (1.0, 0.42, 0.42), isVertical: false),
    VideoSpec(filename: "vid_water_cycle.mp4", title: "Journey of a Raindrop", bgHex: (0.18, 0.72, 0.54), accentHex: (0.83, 0.93, 1.0), isVertical: false),
    VideoSpec(filename: "vid_quick_fun.mp4", title: "Quick Fun Facts", bgHex: (0.61, 0.48, 1.0), accentHex: (1.0, 0.82, 0.36), isVertical: true)
]

func makePixelBuffer(width: Int, height: Int, spec: VideoSpec, progress: CGFloat) -> CVPixelBuffer? {
    var pxBuf: CVPixelBuffer?
    let attrs: [String: Any] = [
        kCVPixelBufferCGImageCompatibilityKey as String: true,
        kCVPixelBufferCGBitmapContextCompatibilityKey as String: true
    ]
    CVPixelBufferCreate(kCFAllocatorDefault, width, height, kCVPixelFormatType_32ARGB, attrs as CFDictionary, &pxBuf)
    guard let buffer = pxBuf else { return nil }
    CVPixelBufferLockBaseAddress(buffer, [])
    defer { CVPixelBufferUnlockBaseAddress(buffer, []) }

    let ctx = CGContext(
        data: CVPixelBufferGetBaseAddress(buffer),
        width: width,
        height: height,
        bitsPerComponent: 8,
        bytesPerRow: CVPixelBufferGetBytesPerRow(buffer),
        space: CGColorSpaceCreateDeviceRGB(),
        bitmapInfo: CGImageAlphaInfo.noneSkipFirst.rawValue
    )
    guard let g = ctx else { return nil }
    let w = CGFloat(width)
    let h = CGFloat(height)

    g.setFillColor(red: spec.bgHex.0, green: spec.bgHex.1, blue: spec.bgHex.2, alpha: 1.0)
    g.fill(CGRect(x: 0, y: 0, width: w, height: h))

    // Animated orbiting planets / shapes
    let cx = w * 0.5
    let cy = h * 0.52
    g.setFillColor(red: spec.accentHex.0, green: spec.accentHex.1, blue: spec.accentHex.2, alpha: 1.0)
    let sunR: CGFloat = min(w, h) * 0.14
    g.fillEllipse(in: CGRect(x: cx - sunR, y: cy - sunR, width: sunR * 2, height: sunR * 2))

    let orbitR = min(w, h) * 0.32
    let ang = progress * CGFloat.pi * 2.0
    let px = cx + cos(ang) * orbitR
    let py = cy + sin(ang) * orbitR
    let pR = min(w, h) * 0.07
    g.setFillColor(red: 1.0, green: 1.0, blue: 1.0, alpha: 0.92)
    g.fillEllipse(in: CGRect(x: px - pR, y: py - pR, width: pR * 2, height: pR * 2))

    // Progress ribbon at bottom
    g.setFillColor(red: 1.0, green: 1.0, blue: 1.0, alpha: 0.3)
    g.fill(CGRect(x: 24, y: 20, width: w - 48, height: 8))
    g.setFillColor(red: spec.accentHex.0, green: spec.accentHex.1, blue: spec.accentHex.2, alpha: 1.0)
    g.fill(CGRect(x: 24, y: 20, width: (w - 48) * progress, height: 8))

    return buffer
}

for spec in specs {
    let url = outDir.appendingPathComponent(spec.filename)
    try? FileManager.default.removeItem(at: url)

    let width = spec.isVertical ? 360 : 640
    let height = spec.isVertical ? 640 : 360
    let fps: Int32 = 24
    let totalFrames = 24 * 6 // 6 seconds smooth loopable sample

    let writer = try AVAssetWriter(outputURL: url, fileType: .mp4)
    let settings: [String: Any] = [
        AVVideoCodecKey: AVVideoCodecType.h264,
        AVVideoWidthKey: width,
        AVVideoHeightKey: height
    ]
    let input = AVAssetWriterInput(mediaType: .video, outputSettings: settings)
    let adaptor = AVAssetWriterInputPixelBufferAdaptor(assetWriterInput: input, sourcePixelBufferAttributes: nil)
    writer.add(input)
    writer.startWriting()
    writer.startSession(atSourceTime: .zero)

    for frameIdx in 0..<totalFrames {
        while !input.isReadyForMoreMediaData {
            Thread.sleep(forTimeInterval: 0.005)
        }
        let progress = CGFloat(frameIdx) / CGFloat(totalFrames - 1)
        if let pb = makePixelBuffer(width: width, height: height, spec: spec, progress: progress) {
            let time = CMTime(value: CMTimeValue(frameIdx), timescale: fps)
            adaptor.append(pb, withPresentationTime: time)
        }
    }
    input.markAsFinished()
    let sem = DispatchSemaphore(value: 0)
    writer.finishWriting { sem.signal() }
    sem.wait()
    print("Generated \(spec.filename)")
}
