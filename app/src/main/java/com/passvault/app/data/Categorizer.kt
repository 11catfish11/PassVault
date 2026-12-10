package com.passvault.app.data

import java.net.URI
import java.util.Locale

/**
 * Reads a login and decides which folder it belongs in.
 *
 * A site that matches weighs far more than a word found in the title, so "Business
 * account" saved from linkedin.com still lands in Social. Ties fall back to [Category.Other].
 */
object Categorizer {

    private class Rule(
        val category: Category,
        val domains: List<String> = emptyList(),
        val suffixes: List<String> = emptyList(),
        val keywords: List<String> = emptyList(),
    )

    private val rules = listOf(
        Rule(
            category = Category.Finance,
            domains = listOf(
                "paypal.com", "stripe.com", "wise.com", "revolut.com", "venmo.com",
                "cash.app", "coinbase.com", "binance.com", "kraken.com", "robinhood.com",
                "chase.com", "bankofamerica.com", "wellsfargo.com", "citibank.com",
                "capitalone.com", "hsbc.com", "barclays.co.uk", "monzo.com", "klarna.com",
                "americanexpress.com", "mastercard.com", "visa.com", "fidelity.com",
                "schwab.com", "vanguard.com", "n26.com", "bunq.com", "mbank.cz",
            ),
            suffixes = listOf(".bank"),
            keywords = listOf(
                "bank", "banking", "credit card", "debit card", "mortgage", "loan",
                "invoice", "billing", "payment", "paypal", "stripe", "revolut", "wise",
                "savings", "checking", "wallet", "crypto", "brokerage", "investment",
                "invest", "pension", "401k", "iban", "tax", "taxes", "refund",
                "insurance", "premium", "statement",
            ),
        ),
        Rule(
            category = Category.Email,
            domains = listOf(
                "mail.google.com", "gmail.com", "outlook.com", "live.com", "hotmail.com",
                "protonmail.com", "proton.me", "yahoo.com", "fastmail.com", "zoho.com",
                "tutanota.com", "mail.com", "icloud.com", "gmx.com", "yandex.com",
            ),
            keywords = listOf(
                "email", "e-mail", "mail", "inbox", "gmail", "outlook", "webmail",
                "mailbox", "imap", "smtp", "newsletter", "postmaster",
            ),
        ),
        Rule(
            category = Category.Developer,
            domains = listOf(
                "github.com", "gitlab.com", "bitbucket.org", "npmjs.com", "docker.com",
                "hub.docker.com", "aws.amazon.com", "console.aws.amazon.com",
                "cloud.google.com", "portal.azure.com", "digitalocean.com", "vercel.com",
                "netlify.com", "heroku.com", "railway.app", "render.com", "supabase.com",
                "firebase.google.com", "mongodb.com", "openai.com", "anthropic.com",
                "cloudflare.com", "sentry.io", "datadoghq.com", "postman.com",
                "stackoverflow.com", "atlassian.net", "linode.com", "hetzner.com",
            ),
            keywords = listOf(
                "api", "api key", "token", "ssh", "server", "database", "deploy",
                "docker", "kubernetes", "repo", "repository", "git", "npm", "pypi",
                "sdk", "webhook", "staging", "sandbox", "console", "dashboard",
                "admin panel", "cli", "hosting", "domain", "dns",
            ),
        ),
        Rule(
            category = Category.Gaming,
            domains = listOf(
                "steampowered.com", "store.steampowered.com", "steamcommunity.com",
                "epicgames.com", "playstation.com", "xbox.com", "nintendo.com",
                "riotgames.com", "battle.net", "blizzard.com", "ea.com", "ubisoft.com",
                "gog.com", "itch.io", "roblox.com", "minecraft.net", "rockstargames.com",
            ),
            keywords = listOf(
                "game", "games", "gaming", "steam", "xbox", "playstation", "nintendo",
                "epic games", "riot", "battle.net", "guild", "esports", "minecraft",
                "roblox", "fortnite", "world of warcraft", "gamertag",
            ),
        ),
        Rule(
            category = Category.Shopping,
            domains = listOf(
                "amazon.com", "amazon.co.uk", "amazon.de", "ebay.com", "etsy.com",
                "aliexpress.com", "alibaba.com", "walmart.com", "target.com",
                "bestbuy.com", "ikea.com", "shopify.com", "temu.com", "shein.com",
                "zalando.com", "asos.com", "wayfair.com", "costco.com", "flipkart.com",
                "notino.com", "idealo.de",
            ),
            keywords = listOf(
                "shop", "shopping", "store", "cart", "order", "orders", "checkout",
                "retail", "marketplace", "delivery", "coupon", "wishlist", "buy",
                "purchase", "returns", "amazon", "ebay", "etsy", "alza",
            ),
        ),
        Rule(
            category = Category.Social,
            domains = listOf(
                "facebook.com", "instagram.com", "twitter.com", "tiktok.com",
                "reddit.com", "snapchat.com", "discord.com", "pinterest.com",
                "tumblr.com", "threads.net", "whatsapp.com", "telegram.org",
                "linkedin.com", "mastodon.social", "bsky.app", "vkontakte.ru",
                "weibo.com", "strava.com",
            ),
            keywords = listOf(
                "social", "profile", "friends", "followers", "feed", "post",
                "facebook", "instagram", "twitter", "tiktok", "discord", "reddit",
                "snapchat", "linkedin", "mastodon", "bluesky", "telegram", "whatsapp",
            ),
        ),
        Rule(
            category = Category.Work,
            domains = listOf(
                "slack.com", "teams.microsoft.com", "notion.so", "atlassian.com",
                "asana.com", "monday.com", "zoom.us", "workday.com", "greenhouse.io",
                "lever.co", "trello.com", "miro.com", "figma.com", "airtable.com",
                "salesforce.com", "hubspot.com", "office.com", "sharepoint.com",
                "calendly.com", "docusign.com", "bamboohr.com", "personio.de",
            ),
            keywords = listOf(
                "work", "office", "corporate", "intranet", "payroll", "hr portal",
                "employee", "staff", "team", "client", "contractor", "agency",
                "timesheet", "sprint", "project", "employer", "onboarding",
                "slack", "notion", "jira", "confluence", "zoom", "workspace",
            ),
        ),
        Rule(
            category = Category.Education,
            domains = listOf(
                "coursera.org", "edx.org", "udemy.com", "khanacademy.org",
                "duolingo.com", "udacity.com", "skillshare.com", "brilliant.org",
                "chegg.com", "moodle.org", "blackboard.com", "canvas.instructure.com",
                "unibas.ch", "cuni.cz",
            ),
            suffixes = listOf(".edu", ".ac.uk", ".edu.au"),
            keywords = listOf(
                "school", "university", "college", "student", "campus", "course",
                "courses", "class", "classroom", "exam", "grades", "tutor",
                "learning", "academy", "library", "scholarship", "lecture",
                "seminar", "coursera", "udemy", "duolingo",
            ),
        ),
        Rule(
            category = Category.Travel,
            domains = listOf(
                "booking.com", "airbnb.com", "expedia.com", "hotels.com",
                "tripadvisor.com", "kayak.com", "skyscanner.net", "united.com",
                "delta.com", "lufthansa.com", "ryanair.com", "easyjet.com",
                "uber.com", "lyft.com", "bolt.eu", "trainline.com", "flixbus.com",
                "marriott.com", "hilton.com", "ihg.com",
            ),
            suffixes = listOf(".travel"),
            keywords = listOf(
                "travel", "flight", "flights", "airline", "airport", "hotel",
                "booking", "reservation", "trip", "train", "rental", "holiday",
                "vacation", "itinerary", "boarding", "check-in", "loyalty",
                "booking.com", "airbnb", "expedia", "uber",
            ),
        ),
        Rule(
            category = Category.Health,
            domains = listOf(
                "nhs.uk", "kaiserpermanente.org", "mychart.com", "cvs.com",
                "walgreens.com", "boots.com", "fitbit.com", "myfitnesspal.com",
                "peloton.com", "headspace.com", "calm.com", "zwift.com",
            ),
            keywords = listOf(
                "health", "medical", "doctor", "clinic", "hospital", "pharmacy",
                "prescription", "dental", "dentist", "patient", "surgery",
                "therapy", "therapist", "wellness", "fitness", "gym", "vitamins",
            ),
        ),
        Rule(
            category = Category.Government,
            domains = listOf(
                "irs.gov", "usa.gov", "gov.uk", "ssa.gov", "dmv.org",
                "mvd.ru", "gov.cz", "admin.ch",
            ),
            suffixes = listOf(".gov", ".gov.uk", ".gov.au", ".gouv.fr", ".mil", ".gv.at"),
            keywords = listOf(
                "government", "tax office", "dmv", "passport", "licence", "license",
                "permit", "council", "ministry", "benefits", "citizen", "identity",
                "immigration", "voter", "census", "customs", "id card",
            ),
        ),
        Rule(
            category = Category.Entertainment,
            domains = listOf(
                "netflix.com", "spotify.com", "youtube.com", "disneyplus.com",
                "hulu.com", "max.com", "primevideo.com", "twitch.tv",
                "soundcloud.com", "deezer.com", "tidal.com", "crunchyroll.com",
                "appletv.com", "paramountplus.com", "peacocktv.com", "audible.com",
            ),
            keywords = listOf(
                "netflix", "spotify", "youtube", "streaming", "movie", "movies",
                "music", "podcast", "cinema", "concert", "series", "episode",
                "twitch", "disney", "hbo", "audible",
            ),
        ),
    )

    /**
     * Scores every category and returns the strongest. Anything under the floor is
     * [Category.Other] rather than a guess with nothing behind it.
     */
    fun classify(
        title: String,
        username: String,
        url: String,
        notes: String = "",
    ): Category {
        val host = hostOf(url)
        val inTitle = title.lowercase(Locale.ROOT)
        val inUser = username.lowercase(Locale.ROOT)
        val inUrl = url.lowercase(Locale.ROOT)
        val inNotes = notes.lowercase(Locale.ROOT)

        var best = Category.Other
        var bestScore = 0

        for (rule in rules) {
            var score = 0

            for (domain in rule.domains) {
                if (host.isNotEmpty() && (host == domain || host.endsWith(".$domain"))) {
                    score += 120
                } else if (domain.length >= 6 && inUrl.contains(domain)) {
                    score += 70
                }
            }

            for (suffix in rule.suffixes) {
                if (host.endsWith(suffix)) score += 110
            }

            for (keyword in rule.keywords) {
                if (keyword.contains(' ')) {
                    if (inTitle.contains(keyword)) score += 14
                    if (inNotes.contains(keyword)) score += 4
                } else {
                    if (containsWord(inTitle, keyword)) score += 12
                    if (containsWord(inUrl, keyword)) score += 7
                    if (containsWord(inUser, keyword)) score += 5
                    if (containsWord(inNotes, keyword)) score += 3
                }
            }

            if (score > bestScore) {
                bestScore = score
                best = rule.category
            }
        }

        return if (bestScore >= 6) best else Category.Other
    }

    /** The bare host of a typed address, tolerating a missing scheme or a stray path. */
    fun hostOf(url: String): String {
        val raw = url.trim()
        if (raw.isEmpty()) return ""
        val candidate = if (raw.contains("://")) raw else "https://$raw"
        val host = try {
            URI(candidate).host ?: ""
        } catch (e: Exception) {
            ""
        }
        return host.lowercase(Locale.ROOT).removePrefix("www.")
    }

    /** Whole-word match, so "work" is not found inside "network". */
    private fun containsWord(haystack: String, word: String): Boolean {
        if (haystack.isEmpty() || word.isEmpty()) return false
        var index = haystack.indexOf(word)
        while (index >= 0) {
            val before: Char? = if (index == 0) null else haystack[index - 1]
            val afterIndex = index + word.length
            val after: Char? = if (afterIndex >= haystack.length) null else haystack[afterIndex]
            val startsClean = before == null || !before.isLetterOrDigit()
            val endsClean = after == null || !after.isLetterOrDigit()
            if (startsClean && endsClean) return true
            index = haystack.indexOf(word, index + 1)
        }
        return false
    }
}
