package com.spendsense.app.sms

import com.spendsense.app.data.Category
import com.spendsense.app.data.Transaction
import com.spendsense.app.data.TxType
import java.util.Locale

/**
 * Rule-based parser for Indian bank / UPI / card transaction SMS alerts.
 * Pure Kotlin (no Android dependencies) so it can be unit tested on the JVM.
 */
object SmsParser {

    private data class AmountMatch(val value: Double, val start: Int, val end: Int)

    private data class Span(val start: Int, val end: Int)

    // ---------------------------------------------------------------------------------------------
    // Public API
    // ---------------------------------------------------------------------------------------------

    fun parse(body: String?, sender: String?, timestamp: Long): Transaction? {
        if (body.isNullOrBlank()) return null
        if (isPersonalPhoneSender(sender)) return null
        val original = cleanOriginal(body)
        val text = original.lowercase(Locale.ROOT)
        if (text.length < 8) return null
        if (isExcluded(text)) return null

        val amount = extractAmount(text) ?: return null
        if (amount.value <= 0.0 || amount.value > 100_000_000.0) return null

        val type = detectType(text, amount) ?: return null
        val rawMerchant = extractMerchant(original, text, type)
        val category = classify(text, rawMerchant, type)
        val merchant = rawMerchant ?: fallbackMerchant(text, type, category)

        val bank = detectBank(sender, text)
        val account = detectAccount(text)
        val senderKey = sender?.trim()?.uppercase(Locale.ROOT) ?: "UNKNOWN"
        val sourceKey = "sms:$senderKey:$timestamp:${text.hashCode()}"

        return Transaction(
            amount = amount.value,
            type = type,
            merchant = merchant,
            category = category,
            timestamp = timestamp,
            account = account,
            bank = bank,
            originalSms = original,
            sender = sender?.trim(),
            isManual = false,
            isDemo = false,
            sourceKey = sourceKey
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Normalisation & exclusions
    // ---------------------------------------------------------------------------------------------

    private fun cleanOriginal(body: String): String = body
        .replace('\u00A0', ' ')
        .replace('\u200B', ' ')
        .replace('\u202F', ' ')
        .replace('\u2007', ' ')
        .replace(Regex("\\s+"), " ")
        .trim()

    private val EXCLUDE_PATTERNS = listOf(
        // OTP / verification messages
        Regex("""\b(otp|o\.t\.p|one[\s-]?time\s+password|verification\s+code|passcode|secret\s+code)\b"""),
        // Failed / reversed / declined transactions
        Regex("""\b(failed|failure|declined|unsuccessful|not\s+processed|cancell?ed|reversed|reversal|insufficient|invalid\s+(?:pin|mpin|upi)|expired|timed\s+out)\b"""),
        // Requests, future debits, dues and reminders
        Regex("""\b(will\s+be\s+(?:debited|credited|deducted|charged|withdrawn)|would\s+be\s+(?:debited|credited)|is\s+due|are\s+due|due\s+(?:on|date|by|in)|minimum\s+(?:amount\s+)?due|total\s+due|amount\s+due|please\s+pay|pay\s+(?:now|before|by)|requested|request\s+(?:of|for|to)|collect\s+request|payment\s+request|mandate\s+(?:request|created|registered|pending|approval)|upcoming|scheduled|reminder)\b"""),
        // Statements, limits and marketing
        Regex("""\b(statement|outstanding|apply\s+now|avail\s+loan|avail\s+now|pre[\s-]?approved|eligible|loan\s+offer|(?:cashback|festive|special|exclusive)\s+offer|offer\s+valid|you\s+have\s+won|win\s+cash|spin\s+the\s+wheel|cashback\s+on|on\s+your\s+next|valid\s+(?:till|until)|terms\s+apply|shop\s+now|buy\s+now|get\s+(?:flat\s+)?(?:rs\.?|inr|₹)|limited\s+period)\b""")
    )

    private fun isExcluded(text: String): Boolean = EXCLUDE_PATTERNS.any { it.containsMatchIn(text) }

    /** Bank / UPI alerts use alphanumeric sender IDs; 10-digit senders are personal contacts. */
    private fun isPersonalPhoneSender(sender: String?): Boolean {
        val s = sender?.trim() ?: return false
        if (s.any { it.isLetter() }) return false
        val digits = s.count { it.isDigit() }
        return digits >= 10
    }

    // ---------------------------------------------------------------------------------------------
    // Amount
    // ---------------------------------------------------------------------------------------------

    private val CURRENCY_AMOUNT = Regex(
        """(?i)(?<![a-z])(?:rs\.?|inr|₹|rupees)\s*[:\-]?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)|([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(?:rs\.?|inr|₹|rupees)(?![a-z])"""
    )

    private val VERB_AMOUNT = Regex(
        """(?i)\b(?:debited|credited|spent|paid|sent|received|withdrawn|deposited|deducted|charged)\s+(?:by|with|for|of|an\s+amount\s+of|amount\s+of)?\s*(?:rs\.?|inr|₹)?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)"""
    )

    private val BALANCE_BEFORE = Regex("""(?:bal(?:ance)?|limit)\.?\s*(?:is|of|was|at|:|-|=)?\s*$""")
    private val BALANCE_AFTER = Regex("""^\s*(?:is\s+)?(?:your\s+)?(?:available|avl|closing|current)?\s*(?:bal(?:ance)?|limit)\b""")

    private fun extractAmount(text: String): AmountMatch? {
        val candidates = ArrayList<AmountMatch>()
        for (m in CURRENCY_AMOUNT.findAll(text)) {
            val numberGroup = m.groups[1] ?: m.groups[2] ?: continue
            val raw = numberGroup.value.replace(",", "")
            val value = raw.toDoubleOrNull() ?: continue
            val start = m.range.first
            val end = m.range.last + 1
            val before = text.substring(maxOf(0, start - 32), start)
            val after = text.substring(end, minOf(text.length, end + 24))
            if (BALANCE_BEFORE.containsMatchIn(before)) continue
            if (BALANCE_AFTER.containsMatchIn(after)) continue
            candidates.add(AmountMatch(value, start, end))
        }

        if (candidates.isEmpty()) {
            val m = VERB_AMOUNT.find(text) ?: return null
            val group = m.groups[1] ?: return null
            val value = group.value.replace(",", "").toDoubleOrNull() ?: return null
            return AmountMatch(value, group.range.first, group.range.last + 1)
        }
        if (candidates.size == 1) return candidates.first()

        // More than one money amount: pick the one closest to a transaction verb.
        val verbs = collectVerbSpans(text)
        return candidates.minByOrNull { candidate ->
            if (verbs.isEmpty()) candidate.start
            else verbs.minOf { spanDistance(candidate.start, candidate.end, it) }
        } ?: candidates.first()
    }

    // ---------------------------------------------------------------------------------------------
    // Debit / credit detection
    // ---------------------------------------------------------------------------------------------

    private val DEBIT_STRONG = Regex(
        """\b(debited|withdrawn|withdrawal|spent|used\s+(?:for|at)|charged|deducted|purchased?|transferred\s+to|paid\s+to|sent\s+(?!you\b|to\s+you\b)|sent\s+to\s+(?!you\b))"""
    )
    private val CREDIT_STRONG = Regex(
        """\b(credited|received|deposited|refund(?:ed)?|sent\s+(?:to\s+)?you\b|money\s+added|added\s+to\s+(?:your\s+)?(?:a/c|account|wallet)|cashback\s+(?:of\s+)?(?:rs\.?|inr|₹)?\s*[\d,.]+\s+credited)\b"""
    )
    private val WEAK_DEBIT = Regex("""\b(paid|payment\s+of|payment\s+to|towards|sent)\b""")
    private val ANY_VERB = Regex(
        """\b(debited|withdrawn|withdrawal|spent|used\s+(?:for|at)|charged|deducted|purchased?|transferred\s+to|paid|payment\s+of|payment\s+to|towards|sent|credited|received|deposited|refund(?:ed)?|money\s+added)\b"""
    )

    private fun collectVerbSpans(text: String): List<Span> =
        ANY_VERB.findAll(text).map { Span(it.range.first, it.range.last + 1) }.toList()

    private fun spanDistance(start: Int, end: Int, verb: Span): Int = when {
        verb.end <= start -> start - verb.end
        verb.start >= end -> verb.start - end
        else -> 0
    }

    private fun nearestDistance(matches: Sequence<MatchResult>, amount: AmountMatch): Int =
        matches.minOfOrNull { spanDistance(amount.start, amount.end, Span(it.range.first, it.range.last + 1)) }
            ?: Int.MAX_VALUE

    private fun detectType(text: String, amount: AmountMatch): TxType? {
        val debitStrong = DEBIT_STRONG.findAll(text).toList()
        val creditStrong = CREDIT_STRONG.findAll(text).toList()
        val weakDebit = WEAK_DEBIT.containsMatchIn(text)

        if (debitStrong.isEmpty() && creditStrong.isEmpty()) {
            return if (weakDebit) TxType.DEBIT else null
        }
        if (debitStrong.isNotEmpty() && creditStrong.isEmpty()) return TxType.DEBIT
        if (creditStrong.isNotEmpty() && debitStrong.isEmpty()) return TxType.CREDIT

        val debitDistance = nearestDistance(debitStrong.asSequence(), amount)
        val creditDistance = nearestDistance(creditStrong.asSequence(), amount)
        return if (creditDistance < debitDistance) TxType.CREDIT else TxType.DEBIT
    }

    // ---------------------------------------------------------------------------------------------
    // Merchant extraction
    // ---------------------------------------------------------------------------------------------

    private val VPA_DIRECTED = Regex(
        """(?i)\b(?:to|towards|from)\s+(?:vpa\s+)?([a-z0-9][a-z0-9._-]{1,40})@([a-z][a-z0-9.]{1,24})\b(?:\s*\(([^)]{2,60})\))?"""
    )
    private val VPA_ANYWHERE = Regex("""(?i)\b([a-z0-9][a-z0-9._-]{1,40})@([a-z][a-z0-9.]{1,24})\b(?:\s*\(([^)]{2,60})\))?""")

    private val INFO_PATTERN = Regex(
        """(?i)\b(?:info|remark|remarks|narration|description|particulars)\s*[:\-]\s*([^.;\n]+?)(?=\s+(?:ref|utr|txn|available|avl|bal|not\s+you|call|sms|thank|regards)\b|[.;]|$)"""
    )

    private val TOWARDS_CAPTURE = Regex(
        """(?i)\b(?:transfer(?:red)?\s+to|paid\s+to|sent\s+to|payment\s+to|towards|beneficiary\s*[:\-]?|merchant\s*[:\-]?|payee\s*[:\-]?)\s*([^,.;\n]{2,70})"""
    )
    private val TO_CAPTURE = Regex("""(?i)\bto\s+([^,.;\n]{2,70})""")
    private val AT_CAPTURE = Regex("""(?i)\bat\s+([^,.;\n]{2,70})""")
    private val BY_FROM_CAPTURE = Regex("""(?i)\b(?:by|from)\s+([^,.;\n]{2,70})""")
    private val SLASH_INFO = Regex("""\b(?:UPI|IMPS|NEFT|RTGS)/(?:[A-Za-z0-9]+/)*([A-Za-z][A-Za-z0-9&._'-]{2,})""")

    private val CANDIDATE_STOP = Regex(
        """(?i)\s+(?:on|via|using|from|ref|refno|reference|utr|txn|for|with|and|avl|avail|available|bal|balance|not\s+you|call|sms|towards|upi|imps|neft|rtgs)\b.*$"""
    )

    private val GENERIC_WORDS = setOf(
        "upi", "imps", "neft", "rtgs", "p2m", "p2a", "p2p", "pos", "atm", "ref", "refno", "reference",
        "txn", "txnid", "transaction", "payment", "payments", "sent", "received", "transfer", "transferred",
        "info", "successful", "success", "completed", "debited", "credited", "bank", "banking", "online",
        "mobile", "internet", "billpay", "bill", "merchant", "vpa", "ach", "nach", "ecs", "dr", "cr",
        "by", "to", "from", "via", "a/c", "ac", "account", "acc", "card", "utr", "your", "the", "a", "an",
        "this", "my", "please", "available", "avl", "bal", "balance", "amount", "rs", "inr", "money", "cash",
        "wallet", "load", "add", "credit", "debit", "unknown", "null", "na", "none", "qr", "pay",
        "services", "ltd", "limited", "pvt", "private"
    )

    private val BANK_ONLY_WORDS = setOf(
        "hdfc", "hdfcbk", "sbi", "sbib", "sbiinb", "icici", "icicib", "axis", "axisbk", "kotak", "kotakb",
        "pnb", "pnbsms", "bob", "bobtxn", "canara", "cnrb", "idfc", "idfcbk", "indusind", "indus", "yesbk",
        "yesb", "rbl", "rblbnk", "federal", "fedbnk", "aubl", "aubank", "equitas", "bandhan", "jkb", "citibank",
        "hsbc", "dbs", "baroda", "bank", "banking", "unionb", "boi", "iob", "uco", "scb"
    )

    private fun looksLikeBankName(lower: String): Boolean {
        val words = lower.split(Regex("\\s+")).map { it.trim('.', ',', ':', ';', '-', '\'', '"') }
        return words.any { it in BANK_ONLY_WORDS } || lower.contains(" bank")
    }

    private val GENERIC_PHRASES = listOf(
        "your account", "your a/c", "your ac", "the account", "a/c", "account", "credit card", "debit card",
        "bank account", "savings account", "current account", "upi", "vpa", "wallet", "bank", "card"
    )

    private fun extractMerchant(original: String, text: String, type: TxType): String? {
        // 1. Explicit VPA, e.g. "to VPA swiggy@axisbank (Swiggy)" or "from rahul@okaxis"
        VPA_DIRECTED.find(original)?.let { m ->
            val name = m.groupValues[3]
            if (name.isNotBlank()) cleanCandidate(name)?.let { return normalizeMerchant(it) }
            merchantFromHandle(m.groupValues[1])?.let { return it }
        }

        // 2. Structured "Info:" / "Narration:" field
        INFO_PATTERN.find(original)?.let { m ->
            merchantFromInfo(m.groupValues[1])?.let { return it }
        }

        // 3. "Transfer to X", "towards X", "paid to X", "beneficiary X"
        TOWARDS_CAPTURE.find(original)?.let { m ->
            cleanCandidate(m.groupValues[1])?.let { return normalizeMerchant(it) }
        }

        // ATM withdrawals often mention the city after "at"; that is not a merchant.
        if (CASH_KW.containsMatchIn(text)) return null

        // 4. Generic "to X"
        TO_CAPTURE.find(original)?.let { m ->
            cleanCandidate(m.groupValues[1])?.let { return normalizeMerchant(it) }
        }

        // 5. Card spends: "at Amazon"
        AT_CAPTURE.find(original)?.let { m ->
            cleanCandidate(m.groupValues[1])?.let { return normalizeMerchant(it) }
        }

        // 6. "by SALARY", "from Rahul Sharma"
        BY_FROM_CAPTURE.find(original)?.let { m ->
            cleanCandidate(m.groupValues[1])?.let { return normalizeMerchant(it) }
        }

        // 7. Any leftover VPA in the message (often without "to")
        VPA_ANYWHERE.find(original)?.let { m ->
            val name = m.groupValues[3]
            if (name.isNotBlank()) cleanCandidate(name)?.let { return normalizeMerchant(it) }
            merchantFromHandle(m.groupValues[1])?.let { return it }
        }

        // 8. Slash-separated UPI narration without an "Info:" label
        SLASH_INFO.find(original)?.let { m ->
            val candidate = m.groupValues[1]
            if (!isGenericToken(candidate)) {
                cleanCandidate(candidate)?.let { return normalizeMerchant(it) }
            }
        }

        return null
    }

    private fun cleanCandidate(raw: String): String? {
        var s = raw.trim().trim(' ', '.', ',', ';', ':', '-', '(', ')', '"', '\'', '/')
        if (s.length < 2) return null
        if (s.contains("@")) return null

        // Cut trailing clauses like "on 01-01-24", "via UPI", "Ref 1234"
        s = CANDIDATE_STOP.replace(s, "").trim()
        s = s.trim(' ', '.', ',', ';', ':', '-', '(', ')', '"', '\'', '/')
        // Remove trailing standalone transaction noise
        s = s.replace(Regex("""(?i)\s+(?:rs\.?|inr|₹)?\s*[\d,.]+\s*$"""), "").trim()
        if (s.length < 2 || s.length > 48) return null

        val lower = s.lowercase(Locale.ROOT)
        if (GENERIC_PHRASES.any { lower == it || lower.startsWith("$it ") }) return null
        if (Regex("""^[\d\s./-]+$""").matches(lower)) return null
        if (Regex("""\d{4,}""").containsMatchIn(lower)) return null

        val words = lower.split(Regex("\\s+")).map { it.trim('.', ',', ':', ';', '-', '\'', '"') }.filter { it.isNotEmpty() }
        if (words.isEmpty()) return null
        if (words.all { isGenericToken(it) }) return null
        if (isGenericToken(words.first())) return null
        if (looksLikeBankName(lower)) return null
        if (words.size == 1 && words.first().length < 3) return null

        // Reject candidates that are mostly digits or dates
        val letters = s.count { it.isLetter() }
        if (letters < 2) return null
        return s
    }

    private fun isGenericToken(token: String): Boolean {
        val t = token.lowercase(Locale.ROOT).trim('.', ',', ':', ';', '-', '\'', '"')
        return t.isEmpty() || t in GENERIC_WORDS || t.matches(Regex("""\d+"""))
    }

    private fun merchantFromInfo(info: String): String? {
        val trimmed = info.trim().trim('.', ',', ';', ':', '-')
        if (trimmed.isEmpty()) return null

        // A VPA inside the info field
        VPA_ANYWHERE.find(trimmed)?.let { m ->
            val name = m.groupValues[3]
            if (name.isNotBlank()) cleanCandidate(name)?.let { return normalizeMerchant(it) }
            merchantFromHandle(m.groupValues[1])?.let { return it }
        }

        val segments = trimmed.split('/', '|', '\\', '*', '-').map { it.trim() }.filter { it.isNotEmpty() }
        for (segment in segments.reversed()) {
            if (segment.contains("@")) continue
            if (isGenericToken(segment)) continue
            if (Regex("""\d{4,}""").containsMatchIn(segment)) continue
            cleanCandidate(segment)?.let { return normalizeMerchant(it) }
        }
        return null
    }

    private fun merchantFromHandle(rawHandle: String): String? {
        val handle = rawHandle.lowercase(Locale.ROOT).trim('.', '_', '-')
        if (handle.length < 3) return null
        if (handle.startsWith("paytmqr") || handle.startsWith("paytmqr")) return "Paytm QR"
        if (isGenericToken(handle)) return null

        brandFor(handle)?.let { return it }

        val cleaned = handle
            .replace(Regex("""[._-]+"""), " ")
            .replace(Regex("""\d+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (cleaned.length < 3) return null
        if (isGenericToken(cleaned)) return null
        val words = cleaned.split(" ")
        if (words.all { isGenericToken(it) }) return null
        if (looksLikeBankName(cleaned)) return null
        return titleCase(cleaned)
    }

    // ---------------------------------------------------------------------------------------------
    // Brand normalisation
    // ---------------------------------------------------------------------------------------------

    private val BRANDS: List<Pair<Regex, String>> = listOf(
        Regex("""(?i)\b(?:swiggy\s+instamart|instamart)\b""") to "Swiggy Instamart",
        Regex("""(?i)\bswiggy\b""") to "Swiggy",
        Regex("""(?i)\bzomato\b""") to "Zomato",
        Regex("""(?i)\b(?:bigbasket|big\s+basket)\b""") to "BigBasket",
        Regex("""(?i)\bblinkit\b""") to "Blinkit",
        Regex("""(?i)\bzepto\b""") to "Zepto",
        Regex("""(?i)\b(?:d[\s-]?mart|dmart)\b""") to "DMart",
        Regex("""(?i)\breliance\s+fresh\b""") to "Reliance Fresh",
        Regex("""(?i)\b(?:amazon\s+prime|prime\s+video)\b""") to "Prime Video",
        Regex("""(?i)\bamazon\b""") to "Amazon",
        Regex("""(?i)\bflipkart\b""") to "Flipkart",
        Regex("""(?i)\bmyntra\b""") to "Myntra",
        Regex("""(?i)\bajio\b""") to "AJIO",
        Regex("""(?i)\bmeesho\b""") to "Meesho",
        Regex("""(?i)\bnykaa\b""") to "Nykaa",
        Regex("""(?i)\bdecathlon\b""") to "Decathlon",
        Regex("""(?i)\bcroma\b""") to "Croma",
        Regex("""(?i)\btanishq\b""") to "Tanishq",
        Regex("""(?i)\bikea\b""") to "IKEA",
        Regex("""(?i)\bzudio\b""") to "Zudio",
        Regex("""(?i)\bwestside\b""") to "Westside",
        Regex("""(?i)\bpantaloons\b""") to "Pantaloons",
        Regex("""(?i)\b(?:shoppers\s+stop)\b""") to "Shoppers Stop",
        Regex("""(?i)\bnetflix\b""") to "Netflix",
        Regex("""(?i)\b(?:jiohotstar|hotstar|disney)\b""") to "JioHotstar",
        Regex("""(?i)\bspotify\b""") to "Spotify",
        Regex("""(?i)\bbookmyshow\b""") to "BookMyShow",
        Regex("""(?i)\bpvr\b""") to "PVR Cinemas",
        Regex("""(?i)\binox\b""") to "INOX",
        Regex("""(?i)\bsony\s*liv\b""") to "SonyLIV",
        Regex("""(?i)\bzee5\b""") to "ZEE5",
        Regex("""(?i)\baudible\b""") to "Audible",
        Regex("""(?i)\byoutube\b""") to "YouTube",
        Regex("""(?i)\buber\b""") to "Uber",
        Regex("""(?i)\bola\b""") to "Ola",
        Regex("""(?i)\brapido\b""") to "Rapido",
        Regex("""(?i)\birctc\b""") to "IRCTC",
        Regex("""(?i)\bindigo\b""") to "IndiGo",
        Regex("""(?i)\bair\s+india\b""") to "Air India",
        Regex("""(?i)\bspicejet\b""") to "SpiceJet",
        Regex("""(?i)\bvistara\b""") to "Vistara",
        Regex("""(?i)\bakasa\b""") to "Akasa Air",
        Regex("""(?i)\b(?:makemytrip|make\s+my\s+trip)\b""") to "MakeMyTrip",
        Regex("""(?i)\bgoibibo\b""") to "Goibibo",
        Regex("""(?i)\bcleartrip\b""") to "Cleartrip",
        Regex("""(?i)\beasemytrip\b""") to "EaseMyTrip",
        Regex("""(?i)\bixigo\b""") to "ixigo",
        Regex("""(?i)\byatra\b""") to "Yatra",
        Regex("""(?i)\bredbus\b""") to "RedBus",
        Regex("""(?i)\bairbnb\b""") to "Airbnb",
        Regex("""(?i)\boyo\b""") to "OYO",
        Regex("""(?i)\bbooking\.com\b""") to "Booking.com",
        Regex("""(?i)\bagoda\b""") to "Agoda",
        Regex("""(?i)\b(?:indian\s+oil|iocl)\b""") to "Indian Oil",
        Regex("""(?i)\b(?:hpcl|hindustan\s+petroleum)\b""") to "HPCL",
        Regex("""(?i)\b(?:bpcl|bharat\s+petroleum)\b""") to "BPCL",
        Regex("""(?i)\bfastag\b""") to "FASTag",
        Regex("""(?i)\bpharmeasy\b""") to "PharmEasy",
        Regex("""(?i)\bnetmeds\b""") to "Netmeds",
        Regex("""(?i)\b(?:tata\s*1mg|1mg)\b""") to "Tata 1mg",
        Regex("""(?i)\b(?:cult\.fit|cultfit|cult)\b""") to "Cult.fit",
        Regex("""(?i)\bpracto\b""") to "Practo",
        Regex("""(?i)\blenskart\b""") to "Lenskart",
        Regex("""(?i)\bthyrocare\b""") to "Thyrocare",
        Regex("""(?i)\bdr\s+lal\b""") to "Dr Lal PathLabs",
        Regex("""(?i)\bapollo\b""") to "Apollo",
        Regex("""(?i)\bzerodha\b""") to "Zerodha",
        Regex("""(?i)\bgroww\b""") to "Groww",
        Regex("""(?i)\bupstox\b""") to "Upstox",
        Regex("""(?i)\bangel\s+one\b""") to "Angel One",
        Regex("""(?i)\bsmallcase\b""") to "smallcase",
        Regex("""(?i)\bindmoney\b""") to "INDmoney",
        Regex("""(?i)\bwazirx\b""") to "WazirX",
        Regex("""(?i)\bcoindcx\b""") to "CoinDCX",
        Regex("""(?i)\bairtel\b""") to "Airtel",
        Regex("""(?i)\bjio\b""") to "Jio",
        Regex("""(?i)\bbescom\b""") to "BESCOM",
        Regex("""(?i)\bmseb\b""") to "MSEB",
        Regex("""(?i)\btata\s+power\b""") to "Tata Power",
        Regex("""(?i)\badani\s+electricity\b""") to "Adani Electricity",
        Regex("""(?i)\bindane\b""") to "Indane Gas",
        Regex("""(?i)\bhp\s+gas\b""") to "HP Gas",
        Regex("""(?i)\bbharat\s+gas\b""") to "Bharat Gas",
        Regex("""(?i)\btata\s+sky\b""") to "Tata Play",
        Regex("""(?i)\bact\s+fibernet\b""") to "ACT Fibernet",
        Regex("""(?i)\bphonepe\b""") to "PhonePe",
        Regex("""(?i)\bgoogle\s+pay\b|\bgpay\b""") to "Google Pay",
        Regex("""(?i)\bpaytm\b""") to "Paytm",
        Regex("""(?i)\bcred\b""") to "CRED",
        Regex("""(?i)\blic\b""") to "LIC",
        Regex("""(?i)\batm\b""") to "ATM Withdrawal",
        Regex("""(?i)\bsalary\b""") to "Salary",
        Regex("""(?i)\brent\b""") to "Rent"
    )

    private fun brandFor(text: String): String? = BRANDS.firstOrNull { it.first.containsMatchIn(text) }?.second

    private val ACRONYMS = setOf("LIC", "IRCTC", "OYO", "PVR", "BESCOM", "MSEB", "ATM", "UPI", "SIP", "EMI", "KFC", "H&M", "IKEA", "HPCL", "BPCL", "FASTag", "DMart", "AJIO")

    private fun titleCase(input: String): String = input
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            if (word in ACRONYMS) word
            else word.lowercase(Locale.ROOT).replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
        }

    private fun normalizeMerchant(raw: String): String {
        val cleaned = raw.replace(Regex("\\s+"), " ").trim()
        brandFor(cleaned)?.let { return it }
        val isAllCaps = cleaned == cleaned.uppercase(Locale.ROOT) && cleaned.any { it.isLetter() }
        val isAllLower = cleaned == cleaned.lowercase(Locale.ROOT) && cleaned.any { it.isLetter() }
        return when {
            isAllCaps || isAllLower -> titleCase(cleaned)
            else -> cleaned.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
        }
    }

    private fun fallbackMerchant(text: String, type: TxType, category: Category): String {
        return if (type == TxType.CREDIT) {
            when {
                text.contains("salary") -> "Salary"
                text.contains("refund") -> "Refund"
                text.contains("cashback") -> "Cashback"
                text.contains("upi") || text.contains("vpa") -> "UPI Credit"
                else -> "Bank Credit"
            }
        } else {
            when {
                text.contains("atm") || text.contains("cash withdrawal") -> "ATM Withdrawal"
                text.contains("credit card") -> "Credit Card Spend"
                text.contains("upi") || text.contains("vpa") || text.contains("@") -> "UPI Payment"
                text.contains("card") -> "Card Payment"
                category == Category.TRANSFERS -> "Bank Transfer"
                else -> "Bank Debit"
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Category classification
    // ---------------------------------------------------------------------------------------------

    private fun kw(vararg words: String): Regex = Regex(
        """(?<![a-z0-9])(?:${words.joinToString("|") { Regex.escape(it) }})(?![a-z0-9])"""
    )

    private val CASH_KW = kw(
        "atm", "cash withdrawal", "cash withdraw", "cash wdl", "withdrawn", "cash@", "cash dispense", "nfs"
    )
    private val INVESTMENTS_KW = kw(
        "zerodha", "groww", "upstox", "angel one", "icici direct", "hdfc securities", "kotak securities",
        "mutual fund", "mutual funds", "mf purchase", "sip", "nps", "ppf", "elss", "demat", "shares", "stocks",
        "smallcase", "indmoney", "wazirx", "coindcx", "gold bond", "sovereign gold", "sgb", "fixed deposit",
        "recurring deposit", "fd", "rd", "invest", "investment", "broking", "securities", "trading", "ipo"
    )
    private val BILLS_KW = kw(
        "electricity", "electric bill", "power bill", "bescom", "mseb", "mahavitaran", "adani electricity",
        "tata power", "bsnl", "broadband", "fiber", "fibernet", "wifi", "airtel", "jio", "vodafone", "vi",
        "postpaid", "recharge", "mobile bill", "gas bill", "lpg", "indane", "hp gas", "bharat gas", "water bill",
        "rent", "maintenance", "society", "property tax", "municipal", "emi", "loan emi", "insurance", "lic",
        "premium", "tata sky", "dth", "sun direct", "dish tv", "hathway", "bill", "billpay", "bill payment",
        "utility", "utilities", "tata play", "act fibernet"
    )
    private val TRAVEL_KW = kw(
        "makemytrip", "make my trip", "goibibo", "cleartrip", "yatra", "easemytrip", "ixigo", "airbnb", "oyo",
        "booking.com", "agoda", "trivago", "hotel", "resort", "homestay", "guest house", "flight", "flights",
        "airline", "airways", "indigo", "spicejet", "vistara", "air india", "akasa", "emirates", "qatar airways",
        "lufthansa", "holiday", "tour package", "travels", "travel", "irctc", "visa fee", "passport"
    )
    private val EDUCATION_KW = kw(
        "udemy", "coursera", "byju", "byjus", "unacademy", "vedantu", "physics wallah", "pw", "school", "college",
        "university", "tuition", "course", "exam fee", "exam", "fees", "education", "learning", "upsc", "testbook",
        "academy", "institute", "library", "books", "stationery", "edtech", "coaching"
    )
    private val HEALTH_KW = kw(
        "pharmacy", "medical", "hospital", "clinic", "doctor", "apollo", "pharmeasy", "netmeds", "1mg", "tata 1mg",
        "cult", "cultfit", "cult.fit", "gym", "fitness", "diagnostic", "diagnostics", "path lab", "practo", "dental",
        "optical", "lenskart", "health", "medic", "wellness", "therapy", "physio", "ayurveda", "thyrocare",
        "dr lal", "medicine", "medicines", "lab test", "pharma", "hospital bill", "doctor fee"
    )
    private val ENTERTAINMENT_KW = kw(
        "netflix", "prime video", "amazon prime", "hotstar", "jiohotstar", "disney", "spotify", "youtube premium",
        "youtube", "bookmyshow", "pvr", "inox", "cinepolis", "cinema", "movie", "movies", "gaming", "steam",
        "playstation", "xbox", "audible", "sony liv", "sonyliv", "zee5", "jiocinema", "wynk", "gaana", "sun nxt",
        "voot", "arcade", "bowling", "game", "games", "concert", "event ticket", "kindle unlimited"
    )
    private val GROCERIES_KW = kw(
        "bigbasket", "big basket", "blinkit", "zepto", "instamart", "dmart", "d-mart", "d mart", "reliance fresh",
        "rel fresh", "more retail", "grofers", "jiomart", "grocery", "groceries", "kirana", "supermart",
        "supermarket", "spencers", "spencer's", "nature's basket", "ratnadeep", "vegetables", "fruits", "dairy",
        "milk", "amul", "mother dairy", "heritage fresh", "star bazaar", "vishal mega mart", "vmart", "apna mart",
        "provision store", "general store", "fresh mart"
    )
    private val FOOD_KW = kw(
        "swiggy", "zomato", "dominos", "domino's", "pizza", "pizzeria", "mcdonald", "mcdonalds", "kfc", "burger",
        "restaurant", "restaurants", "cafe", "café", "coffee", "starbucks", "third wave", "chaayos", "chai", "tea",
        "bakery", "biryani", "barbeque", "bbq", "eatfit", "faasos", "behrouz", "food", "dining", "eatery",
        "canteen", "mess", "juice", "ice cream", "bikanervala", "haldiram", "wow momo", "momos", "subway",
        "dunkin", "fine dine", "dhaba", "catering", "chocolate", "dessert", "cake"
    )
    private val TRANSPORT_KW = kw(
        "uber", "ola", "rapido", "namma metro", "metro", "dmrc", "bmrcl", "mmrcl", "metro rail", "metro card",
        "railway", "petrol", "diesel", "fuel", "hpcl", "bpcl", "iocl", "indian oil", "bharat petroleum",
        "hindustan petroleum", "fastag", "toll", "parking", "cab", "auto ride", "rickshaw", "redbus", "abhibus",
        "ksrtc", "msrtc", "apsrtc", "tgsrtc", "state transport", "blusmart", "indrive", "yulu", "bounce", "shell",
        "nayara", "cng", "ev charging", "ola money"
    )
    private val SHOPPING_KW = kw(
        "amazon", "amazon pay", "flipkart", "myntra", "ajio", "meesho", "nykaa", "tata cliq", "tatacliq",
        "snapdeal", "decathlon", "lifestyle", "westside", "pantaloons", "zara", "h&m", "croma", "reliance digital",
        "vijay sales", "ikea", "pepperfry", "shopping", "apparel", "fashion", "footwear", "electronics",
        "jewellery", "jewelry", "tanishq", "caratlane", "mall", "shoppers stop", "max fashion", "bata", "nike",
        "adidas", "puma", "levi", "levis", "zudio", "trends", "reliance trends", "firstcry", "purplle", "mamaearth",
        "boat", "noise", "titan", "fastrack", "lenskart", "croma digital", "electronic", "furniture", "urban ladder",
        "home centre", "homecentre", "store", "retail"
    )
    private val TRANSFERS_KW = kw(
        "upi", "imps", "neft", "rtgs", "transfer", "transferred", "sent to", "paid to", "vpa", "p2p", "p2m",
        "credit card payment", "cc payment", "card payment", "credit card", "wallet", "load money", "add money",
        "bank transfer", "fund transfer"
    )

    private fun classify(text: String, rawMerchant: String?, type: TxType): Category {
        if (type == TxType.CREDIT) return Category.INCOME
        val haystack = (rawMerchant?.lowercase(Locale.ROOT) ?: "") + " " + text
        return when {
            CASH_KW.containsMatchIn(haystack) -> Category.CASH
            INVESTMENTS_KW.containsMatchIn(haystack) -> Category.INVESTMENTS
            BILLS_KW.containsMatchIn(haystack) -> Category.BILLS
            TRAVEL_KW.containsMatchIn(haystack) -> Category.TRAVEL
            EDUCATION_KW.containsMatchIn(haystack) -> Category.EDUCATION
            HEALTH_KW.containsMatchIn(haystack) -> Category.HEALTH
            ENTERTAINMENT_KW.containsMatchIn(haystack) -> Category.ENTERTAINMENT
            GROCERIES_KW.containsMatchIn(haystack) -> Category.GROCERIES
            FOOD_KW.containsMatchIn(haystack) -> Category.FOOD
            TRANSPORT_KW.containsMatchIn(haystack) -> Category.TRANSPORT
            SHOPPING_KW.containsMatchIn(haystack) -> Category.SHOPPING
            TRANSFERS_KW.containsMatchIn(haystack) || haystack.contains("@") -> Category.TRANSFERS
            else -> Category.OTHER
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Bank & account
    // ---------------------------------------------------------------------------------------------

    private val SENDER_BANKS: List<Pair<String, String>> = listOf(
        "HDFC" to "HDFC Bank",
        "ICICI" to "ICICI Bank",
        "AXIS" to "Axis Bank",
        "KOTAK" to "Kotak Mahindra Bank",
        "SBI" to "State Bank of India",
        "PNB" to "Punjab National Bank",
        "BOB" to "Bank of Baroda",
        "CANARA" to "Canara Bank",
        "CNRB" to "Canara Bank",
        "IDFC" to "IDFC FIRST Bank",
        "INDUS" to "IndusInd Bank",
        "YESBK" to "Yes Bank",
        "YESB" to "Yes Bank",
        "RBL" to "RBL Bank",
        "FEDERAL" to "Federal Bank",
        "FEDBNK" to "Federal Bank",
        "AUBL" to "AU Small Finance Bank",
        "AUBANK" to "AU Small Finance Bank",
        "PAYTM" to "Paytm Payments Bank",
        "AIRTEL" to "Airtel Payments Bank",
        "JIOPB" to "Jio Payments Bank",
        "EQUITAS" to "Equitas Small Finance Bank",
        "BANDHAN" to "Bandhan Bank",
        "JKB" to "Jammu & Kashmir Bank",
        "CITI" to "Citibank",
        "HSBC" to "HSBC India",
        "DBS" to "DBS Bank India",
        "UNION" to "Union Bank of India",
        "UNIONB" to "Union Bank of India",
        "BOI" to "Bank of India",
        "IOB" to "Indian Overseas Bank",
        "UCO" to "UCO Bank",
        "CENTRAL" to "Central Bank of India",
        "SOUTH" to "South Indian Bank",
        "KVB" to "Karur Vysya Bank",
        "CSB" to "CSB Bank",
        "DCB" to "DCB Bank",
        "SARASWAT" to "Saraswat Bank",
        "TJSB" to "TJSB Sahakari Bank",
        "COSB" to "Cosmos Bank",
        "ABHYUDAYA" to "Abhyudaya Co-op Bank",
        "BAJAJ" to "Bajaj Finance",
        "AMEX" to "American Express",
        "SCB" to "Standard Chartered",
        "SC" to "Standard Chartered"
    )

    private val BODY_BANKS: List<Pair<Regex, String>> = listOf(
        Regex("""\bhdfc\s+bank\b""") to "HDFC Bank",
        Regex("""\bstate\s+bank\s+of\s+india\b|\bsbi\b""") to "State Bank of India",
        Regex("""\bicici\s+bank\b""") to "ICICI Bank",
        Regex("""\baxis\s+bank\b""") to "Axis Bank",
        Regex("""\bkotak(?:\s+mahindra)?\s+bank\b""") to "Kotak Mahindra Bank",
        Regex("""\bpunjab\s+national\s+bank\b|\bpnb\b""") to "Punjab National Bank",
        Regex("""\bbank\s+of\s+baroda\b""") to "Bank of Baroda",
        Regex("""\bcanara\s+bank\b""") to "Canara Bank",
        Regex("""\bunion\s+bank\b""") to "Union Bank of India",
        Regex("""\bbank\s+of\s+india\b""") to "Bank of India",
        Regex("""\bidfc\s+first\b""") to "IDFC FIRST Bank",
        Regex("""\byes\s+bank\b""") to "Yes Bank",
        Regex("""\bindusind\s+bank\b""") to "IndusInd Bank",
        Regex("""\bfederal\s+bank\b""") to "Federal Bank",
        Regex("""\brbl\s+bank\b""") to "RBL Bank",
        Regex("""\bau\s+small\s+finance\s+bank\b""") to "AU Small Finance Bank",
        Regex("""\bpaytm\s+payments\s+bank\b""") to "Paytm Payments Bank",
        Regex("""\bairtel\s+payments\s+bank\b""") to "Airtel Payments Bank",
        Regex("""\bequitas\s+small\s+finance\s+bank\b""") to "Equitas Small Finance Bank",
        Regex("""\bbandhan\s+bank\b""") to "Bandhan Bank",
        Regex("""\bhsbc\b""") to "HSBC India",
        Regex("""\bcitibank\b""") to "Citibank",
        Regex("""\bdbs\s+bank\b""") to "DBS Bank India",
        Regex("""\bstandard\s+chartered\b""") to "Standard Chartered"
    )

    private fun detectBank(sender: String?, text: String): String? {
        val s = sender?.uppercase(Locale.ROOT)?.replace(Regex("""[^A-Z0-9]"""), "") ?: ""
        if (s.isNotEmpty()) {
            // Longest prefix match first so "YESBK" wins over shorter aliases.
            SENDER_BANKS.sortedByDescending { it.first.length }
                .firstOrNull { s.startsWith(it.first) || s.contains(it.first) }
                ?.let { return it.second }
        }
        BODY_BANKS.firstOrNull { it.first.containsMatchIn(text) }?.let { return it.second }
        return null
    }

    private val ACCOUNT_PATTERN = Regex(
        """(?i)\b(?:a/c|acct|account|card)(?:\s*(?:no\.?|number|ending(?:\s+with)?))?\s*(?:[x*•]{1,4})?\s*(\d{3,4})\b"""
    )

    private fun detectAccount(text: String): String? = ACCOUNT_PATTERN.find(text)?.groupValues?.get(1)
}
