// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// Shared types for stream providers: your own media servers (Plex, Jellyfin) and M3U catalogs.
// Providers are data, never code: CasaPlay does not download and run scripts.

import Foundation

/// Primary providers are always waited for; backups never hold up primary results.
public enum ProviderRole: String, Codable, CaseIterable, Sendable {
    case primary, backup

    public var label: String { self == .primary ? "Primary" : "Backup" }
}

/// Where transport URLs (which can carry tokens) are kept. Keychain in the app.
public protocol SecretStore: Sendable {
    func set(_ value: String, for key: String) throws
    func get(_ key: String) -> String?
    func remove(_ key: String)
}

public final class MemorySecretStore: SecretStore, @unchecked Sendable {
    private let lock = NSLock()
    private var values: [String: String] = [:]
    public init() {}
    public func set(_ value: String, for key: String) throws { lock.withLock { values[key] = value } }
    public func get(_ key: String) -> String? { lock.withLock { values[key] } }
    public func remove(_ key: String) { lock.withLock { _ = values.removeValue(forKey: key) } }
}

public enum ExtensionError: Error, Equatable, LocalizedError {
    case invalidURL
    case insecureURL
    case tooLarge
    case invalidManifest(String)
    case unsupported(String)
    case requestFailed(Int)
    case notFound
    case timedOut
    case duplicate

    public var errorDescription: String? {
        switch self {
        case .invalidURL: return "That address isn't a valid URL."
        case .insecureURL: return "Use an HTTPS address. Plain HTTP is only allowed for devices on your home network."
        case .tooLarge: return "The response was too large."
        case .invalidManifest(let why): return "The response isn't valid: \(why)."
        case .unsupported(let why): return why
        case .requestFailed(let code): return "The server answered with error \(code)."
        case .notFound: return "Nothing found."
        case .timedOut: return "No answer in time."
        case .duplicate: return "This is already added."
        }
    }
}

enum URLPolicy {
    /// HTTPS anywhere; HTTP only for local-network hosts (a server on the user's own LAN).
    static func check(_ url: URL) throws {
        guard let scheme = url.scheme?.lowercased(), let host = url.host?.lowercased(), !host.isEmpty else {
            throw ExtensionError.invalidURL
        }
        if scheme == "https" { return }
        guard scheme == "http", isLocal(host) else { throw ExtensionError.insecureURL }
    }

    static func isLocal(_ host: String) -> Bool {
        if host == "localhost" || host.hasSuffix(".local") || host == "127.0.0.1" { return true }
        let p = host.split(separator: ".").compactMap { Int($0) }
        guard p.count == 4 else { return false }
        return p[0] == 10 || (p[0] == 192 && p[1] == 168) || (p[0] == 172 && (16...31).contains(p[1]))
    }

    /// "https://host/secret-token/catalog.m3u" -> "host"
    static func redacted(_ url: URL) -> String { url.host ?? "unknown source" }
}
