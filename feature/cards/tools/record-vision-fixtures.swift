// Records the Vision OCR fixtures of spec 006's sample tests (plan 006, sample tests).
//
// Vision returns no text in the iOS simulator, so this runs it on a Mac, on the very images the app gives it:
//   1. ./gradlew :feature:cards:iosSimulatorArm64Test --tests '*IosSamplePagesTest*'
//      writes every read of every sample page to feature/cards/build/ocr-pages/ (PGM).
//   2. swift feature/cards/tools/record-vision-fixtures.swift
//      runs Vision on each and writes feature/cards/src/commonTest/resources/ocr/<sample>/vision/page-N-<read>.json.
// Then run the sample tests, and review the change in the fixtures and in the scores before committing.
//
// Settings match VisionTextRecognizer: accurate, no language correction, one piece per word.
import CoreGraphics
import Foundation
import Vision

let module = URL(fileURLWithPath: #filePath).deletingLastPathComponent().deletingLastPathComponent()
let pages = module.appendingPathComponent("build/ocr-pages")
let fixtures = module.appendingPathComponent("src/commonTest/resources/ocr")

func readPgm(_ url: URL) -> CGImage? {
    guard let data = try? Data(contentsOf: url) else { return nil }
    // "P5\n<w> <h>\n255\n" then one byte per pixel.
    var fields: [String] = []
    var index = data.startIndex
    var field = ""
    while fields.count < 4 && index < data.endIndex {
        let c = Character(UnicodeScalar(data[index]))
        index = data.index(after: index)
        if c.isWhitespace { if !field.isEmpty { fields.append(field); field = "" } } else { field.append(c) }
    }
    guard fields.count == 4, fields[0] == "P5", let w = Int(fields[1]), let h = Int(fields[2]) else { return nil }
    let pixels = data[index..<data.endIndex]
    guard pixels.count == w * h, let provider = CGDataProvider(data: Data(pixels) as CFData) else { return nil }
    return CGImage(width: w, height: h, bitsPerComponent: 8, bitsPerPixel: 8, bytesPerRow: w, space: CGColorSpaceCreateDeviceGray(),
                   bitmapInfo: CGBitmapInfo(rawValue: CGImageAlphaInfo.none.rawValue), provider: provider, decode: nil,
                   shouldInterpolate: false, intent: .defaultIntent)
}

func round(_ value: CGFloat, _ places: Double) -> Double { (Double(value) * places).rounded() / places }

func words(_ image: CGImage) throws -> [(text: String, box: [Double], confidence: Double)] {
    let request = VNRecognizeTextRequest()
    request.recognitionLevel = .accurate
    request.usesLanguageCorrection = false
    try VNImageRequestHandler(cgImage: image).perform([request])
    let w = CGFloat(image.width), h = CGFloat(image.height)
    var out: [(String, [Double], Double)] = []
    for line in request.results ?? [] {
        guard let text = line.topCandidates(1).first else { continue }
        let s = text.string
        for match in s.split(whereSeparator: { $0.isWhitespace }) {
            let range = match.startIndex..<match.endIndex
            guard let box = try text.boundingBox(for: range)?.boundingBox else { continue }
            let left = round(box.minX * w, 10), top = round((1 - box.maxY) * h, 10)
            let right = round(box.maxX * w, 10), bottom = round((1 - box.minY) * h, 10)
            out.append((String(match), [left, top, right, bottom], round(CGFloat(text.confidence), 1000)))
        }
    }
    return out.sorted { ($0.1[1], $0.1[0]) < ($1.1[1], $1.1[0]) }
}

func json(_ text: String) -> String {
    let data = try! JSONSerialization.data(withJSONObject: [text], options: [])
    let array = String(data: data, encoding: .utf8)!
    return String(array.dropFirst().dropLast())
}

func number(_ value: Double) -> String { value == value.rounded() ? String(Int(value)) : String(value) }

guard let walker = FileManager.default.enumerator(at: pages, includingPropertiesForKeys: nil) else {
    print("No pages at \(pages.path): run IosSamplePagesTest first."); exit(1)
}
var count = 0
for case let url as URL in walker where url.pathExtension == "pgm" {
    let relative = url.path.replacingOccurrences(of: pages.path + "/", with: "")
    let sample = (relative as NSString).deletingLastPathComponent
    let name = url.deletingPathExtension().lastPathComponent
    guard let image = readPgm(url) else { print("Can't read \(relative)"); exit(1) }
    let lines = try words(image).map { word in
        "  {\"text\":\(json(word.text)),\"box\":[\(word.box.map(number).joined(separator: ","))],\"confidence\":\(number(word.confidence))}"
    }
    let dir = fixtures.appendingPathComponent(sample).appendingPathComponent("vision")
    try FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
    let body = "{\"pieces\": [\n" + lines.joined(separator: ",\n") + "\n]}\n"
    try body.write(to: dir.appendingPathComponent(name + ".json"), atomically: true, encoding: .utf8)
    count += 1
}
print("Recorded \(count) page reads into \(fixtures.path)")
