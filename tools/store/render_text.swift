// macOS CoreText 로 글자를 그려 투명 PNG 로 저장한다 (태국어처럼 성조 부호 배치가 필요한 글자용; Pillow 에 raqm 이 없음)
// 사용: swift tools/store/render_text.swift <PostScript 글꼴 이름> <크기 px> <RRGGBB> <줄 간격 px> <출력.png> <글자(\n 줄바꿈)>
import AppKit

let a = CommandLine.arguments
guard a.count >= 7, let font = NSFont(name: a[1], size: CGFloat(Double(a[2])!)) else {
    FileHandle.standardError.write("usage or font not found\n".data(using: .utf8)!); exit(2)
}
let hex = UInt32(a[3], radix: 16)!
let color = NSColor(srgbRed: CGFloat((hex >> 16) & 0xFF) / 255, green: CGFloat((hex >> 8) & 0xFF) / 255,
                    blue: CGFloat(hex & 0xFF) / 255, alpha: 1)
let spacing = CGFloat(Double(a[4])!)
let text = a[6].replacingOccurrences(of: "\\n", with: "\n")
let para = NSMutableParagraphStyle()
para.lineSpacing = spacing
let s = NSAttributedString(string: text, attributes: [.font: font, .foregroundColor: color, .paragraphStyle: para])
let box = s.boundingRect(with: NSSize(width: 4000, height: 4000), options: [.usesLineFragmentOrigin, .usesFontLeading])
let w = Int(ceil(box.width)) + 4, h = Int(ceil(box.height)) + 8
let rep = NSBitmapImageRep(bitmapDataPlanes: nil, pixelsWide: w, pixelsHigh: h, bitsPerSample: 8, samplesPerPixel: 4,
                           hasAlpha: true, isPlanar: false, colorSpaceName: .deviceRGB, bytesPerRow: 0, bitsPerPixel: 0)!
NSGraphicsContext.saveGraphicsState()
NSGraphicsContext.current = NSGraphicsContext(bitmapImageRep: rep)
s.draw(with: NSRect(x: 2, y: 4, width: CGFloat(w), height: CGFloat(h - 4)), options: [.usesLineFragmentOrigin, .usesFontLeading])
NSGraphicsContext.restoreGraphicsState()
try! rep.representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: a[5]))
