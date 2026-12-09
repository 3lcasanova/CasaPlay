// CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
//
// Apple TV only. Home in the Kairo style: a big area at the top that follows whatever you look at,
// with the shelves under it. Move onto a film and it shows that film. Watch starts it.

#if os(tvOS)

import SwiftUI
import CasaPlayKit

/// What the top area is showing.
struct KairoHero: Equatable {
    enum Source: Equatable {
        case title(DiscoverTitle)
        case library(UUID)
        case none
    }

    var source: Source
    var label: String
    var title: String
    var subtitle: String?
    var progress: Double?
    var overview: String
    var imageURL: URL?
    /// A logo is drawn whole on a dark card; a film's picture fills the card.
    var imageIsLogo: Bool
}

struct KairoHome: View {
    @Environment(AppState.self) private var app
    @Binding var path: [UUID]
    let opener: DiscoverOpener
    let isOpening: Bool
    let message: String?

    @State private var focusedHero: KairoHero?

    var body: some View {
        let hero = focusedHero ?? defaultHero

        VStack(alignment: .leading, spacing: 0) {
            heroArea(hero)
                .frame(height: 470)

            ScrollView {
                LazyVStack(alignment: .leading, spacing: 34) {
                    if app.tmdbClient == nil {
                        TMDBKeyNotice()
                    }
                    if let message {
                        Text(message)
                            .font(.system(size: 22))
                            .foregroundStyle(.red)
                            .padding(.horizontal, 70)
                    }
                    shelves
                }
                .padding(.bottom, 160)
            }
        }
        .overlay {
            if isOpening {
                ProgressView().tint(.white)
            }
        }
        .onChange(of: backdropURL) { _, url in app.homeBackdrop = url }
        .onAppear { app.homeBackdrop = backdropURL }
        .onDisappear { app.homeBackdrop = nil }
    }

    /// Films and shows fill the screen; a logo would look wrong stretched, so it keeps the plain background.
    private var backdropURL: URL? {
        let hero = focusedHero ?? defaultHero
        return hero.imageIsLogo ? nil : hero.imageURL
    }

    // MARK: Hero

    private var defaultHero: KairoHero {
        let feed = app.discover
        if let title = feed.trendingMovies.first(where: { $0.backdropPath != nil }) ?? feed.trendingMovies.first {
            return titleHero(title)
        }
        return KairoHero(source: .none, label: "WELCOME", title: "CasaPlay",
                         subtitle: nil, progress: nil,
                         overview: "Your movies, shows, sports and news in one place.",
                         imageURL: nil, imageIsLogo: false)
    }

    private func titleHero(_ title: DiscoverTitle) -> KairoHero {
        var parts: [String] = [title.isShow ? "TV Show" : "Movie"]
        if let year = title.year { parts.append(String(year)) }
        if let rating = title.rating, rating > 0 { parts.append(String(format: "%.1f", rating)) }
        let picture = (title.backdropPath ?? title.posterPath).flatMap { TMDBClient.backdropURL($0) }
        return KairoHero(source: .title(title), label: "TRENDING", title: title.title,
                         subtitle: parts.joined(separator: "  ·  "), progress: nil,
                         overview: title.overview, imageURL: picture, imageIsLogo: false)
    }

    private func libraryHero(_ item: MediaItem) -> KairoHero {
        let picture = (item.backdropPath ?? item.posterPath).flatMap { TMDBClient.backdropURL($0) }
        return KairoHero(source: .library(item.id), label: "CONTINUE WATCHING", title: item.title,
                         subtitle: item.metaLine, progress: item.canResume ? item.progressFraction : nil,
                         overview: item.overview, imageURL: picture, imageIsLogo: false)
    }

    private func heroArea(_ hero: KairoHero) -> some View {
        HStack(alignment: .top, spacing: 40) {
            VStack(alignment: .leading, spacing: 14) {
                Text(hero.label)
                    .font(.system(size: 22, weight: .bold))
                    .tracking(1.5)
                    .foregroundStyle(Kairo.label)
                Text(hero.title)
                    .font(.system(size: 58, weight: .heavy))
                    .foregroundStyle(.white)
                    .lineLimit(2)
                if let subtitle = hero.subtitle {
                    Text(subtitle)
                        .font(.system(size: 26, weight: .semibold))
                        .foregroundStyle(.white)
                        .lineLimit(1)
                }
                if let progress = hero.progress {
                    KairoProgress(value: progress)
                        .frame(width: 520, height: 5)
                }
                if !hero.overview.isEmpty {
                    Text(hero.overview)
                        .font(.system(size: 24))
                        .foregroundStyle(.white.opacity(0.85))
                        .lineLimit(3)
                        .frame(maxWidth: 860, alignment: .leading)
                }
                if hero.source != .none {
                    HStack(spacing: 18) {
                        Button { watch(hero) } label: {
                            Label("Watch", systemImage: "play.fill")
                        }
                        .buttonStyle(KairoActionStyle(primary: true))
                        Button { more(hero) } label: {
                            Text(moreTitle(hero))
                        }
                        .buttonStyle(KairoActionStyle(primary: false))
                    }
                    .padding(.top, 6)
                    .focusSection()
                }
            }
            Spacer(minLength: 0)
            previewCard(hero)
                .frame(width: 760, height: 430)
        }
        .padding(.horizontal, 70)
        .padding(.top, 6)
    }

    private func previewCard(_ hero: KairoHero) -> some View {
        ZStack {
            RoundedRectangle(cornerRadius: 26, style: .continuous).fill(Kairo.card)
            if let url = hero.imageURL {
                CachedAsyncImage(url: url) { phase in
                    if let image = phase.image {
                        if hero.imageIsLogo {
                            image.resizable().scaledToFit().padding(60)
                        } else {
                            image.resizable().scaledToFill()
                        }
                    }
                }
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 26, style: .continuous))
    }

    private func moreTitle(_ hero: KairoHero) -> String { "Details" }

    private func watch(_ hero: KairoHero) {
        switch hero.source {
        case .title(let title):
            opener.open(title)
        case .library(let id):
            path.append(id)
        case .none:
            break
        }
    }

    private func more(_ hero: KairoHero) { watch(hero) }

    // MARK: Shelves

    @ViewBuilder
    private var shelves: some View {
        let feed = app.discover

        if !app.continueWatching.isEmpty {
            shelf("Continue watching") {
                ForEach(app.continueWatching) { item in
                    Button { path.append(item.id) } label: {
                        KairoPoster(title: item.title,
                                    url: item.posterPath.flatMap { TMDBClient.posterURL($0) },
                                    rating: item.imdbRating ?? item.tmdbRating)
                    }
                    .buttonStyle(KairoCardStyle(onFocus: { focusedHero = libraryHero(item) }))
                }
            }
        }

        TodayShelves()

        titleShelf("Recommended movies", DiscoverFeed.merged([feed.trendingMovies, feed.popularMovies]))
        titleShelf("Recommended shows", DiscoverFeed.merged([feed.trendingTV, feed.popularTV]))
        titleShelf("Top rated movies", feed.topRated)
        titleShelf("Top rated shows", feed.topRatedTV)
        titleShelf("On TV tonight", feed.titles("tv-airingToday"))
        titleShelf("Now playing", feed.titles("m-nowPlaying"))
        titleShelf("Coming soon", feed.titles("m-upcoming"))
        titleShelf("Anime series", feed.titles("tv-anime"))
    }

    @ViewBuilder
    private func titleShelf(_ title: String, _ titles: [DiscoverTitle]) -> some View {
        if !titles.isEmpty {
            shelf(title) {
                ForEach(titles) { item in
                    Button { opener.open(item) } label: {
                        KairoPoster(title: item.title,
                                    url: item.posterPath.flatMap { TMDBClient.posterURL($0) },
                                    rating: item.rating)
                    }
                    .buttonStyle(KairoCardStyle(onFocus: { focusedHero = titleHero(item) }))
                }
            }
        }
    }

    private func shelf<Content: View>(_ title: String, @ViewBuilder content: @escaping () -> Content) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title)
                .font(.system(size: 30, weight: .bold))
                .foregroundStyle(.white)
                .padding(.horizontal, 70)
            ScrollView(.horizontal, showsIndicators: false) {
                LazyHStack(alignment: .top, spacing: 28) {
                    content()
                }
                .padding(.horizontal, 70)
                .padding(.vertical, 24)
            }
            .focusSection()
        }
    }
}

// MARK: - Cards

/// A poster with its rating in a gold badge, and the title underneath.
struct KairoPoster: View {
    let title: String
    let url: URL?
    let rating: Double?

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            ZStack(alignment: .bottomLeading) {
                RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Kairo.card)
                CachedAsyncImage(url: url, maxPixel: 600) { phase in
                    if let image = phase.image {
                        image.resizable().scaledToFill()
                    } else {
                        Text(String(title.prefix(2)).uppercased())
                            .font(.system(size: 40, weight: .heavy))
                            .foregroundStyle(Kairo.secondary)
                    }
                }
                if let rating, rating > 0 {
                    KairoBadge(text: String(format: "%.1f", rating))
                        .padding(10)
                }
            }
            .frame(width: 200, height: 300)
            .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))

            Text(title)
                .font(.system(size: 22, weight: .semibold))
                .foregroundStyle(.white)
                .lineLimit(1)
                .frame(width: 200, alignment: .leading)
        }
    }
}

#endif
