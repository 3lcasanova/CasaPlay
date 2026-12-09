// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// Keeps the stream quality setting the source picker uses.
// Lives as a @MainActor singleton injected via `.environment(ExtensionCenter.shared)`.

import SwiftUI
import CasaPlayKit

@MainActor
@Observable
final class ExtensionCenter {

    static let shared = ExtensionCenter()

    private(set) var qualityMode: QualityMode = .preferUHD

    private init() {
        // Persist quality mode across launches.
        if let raw = UserDefaults.standard.string(forKey: "qualityMode"),
           let mode = QualityMode(rawValue: raw) {
            qualityMode = mode
        }
    }

    func setQualityMode(_ mode: QualityMode) {
        qualityMode = mode
        UserDefaults.standard.set(mode.rawValue, forKey: "qualityMode")
    }
}

// MARK: - QualityMode Codable key

private extension QualityMode {
    var rawValue: String {
        switch self {
        case .preferUHD: return "preferUHD"
        case .uhdOnly: return "uhdOnly"
        case .allowFHDFallback: return "allowFHDFallback"
        case .fhdOnly: return "fhdOnly"
        case .hd720Only: return "hd720Only"
        case .sdOnly: return "sdOnly"
        }
    }
    init?(rawValue: String) {
        switch rawValue {
        case "preferUHD": self = .preferUHD
        case "uhdOnly": self = .uhdOnly
        case "allowFHDFallback": self = .allowFHDFallback
        case "fhdOnly": self = .fhdOnly
        case "hd720Only": self = .hd720Only
        case "sdOnly": self = .sdOnly
        default: return nil
        }
    }
}
