package com.geist.homekey.domain

import java.security.MessageDigest
import java.util.Locale

data class ClassifiedTransaction(
    val cleanTitle: String,
    val type: String,          // EXPENSE | INCOME | HOUSE_DEPOSIT | IGNORE_TRANSFER
    val categoryId: String,
    val isSubscriptionCandidate: Boolean,
)

object TransactionClassifier {

    private val noisePrefixes = listOf(
        "POS DEBIT ",
        "POS PURCHASE ",
        "VISA PURCHASE ",
        "DEBIT CARD PURCHASE ",
        "CHECKCARD ",
        "ACH DEBIT ",
        "ACH CREDIT ",
        "RECURRING PAYMENT ",
        "TST* ",
        "TST*",
        "SQ *",
        "SQ* ",
        "SP * ",
        "PAYPAL *",
        "GOOGLE *",
        "APL* ",
        "AMZN MKTP US*",
    )

    private val internalCardPaymentKeywords = listOf(
        "PAYMENT THANK YOU",
        "PAYMENT - THANK YOU",
        "AUTOPAY PAYMENT",
        "ONLINE PAYMENT THANK YOU",
        "MOBILE PYMT",
        "CREDIT CRD EPAY",
        "CHASE CREDIT CRD",
        "AMEX EPAYMENT",
        "CAPITAL ONE MOBILE",
        "CAPITAL ONE ONLINE PYMT",
        "DISCOVER E-PAYMENT",
        "CITI AUTOPAY",
        "CARDMEMBER SERV WEB PYMT",
        "AUTOMATIC PAYMENT - THANK",
    )

    private val houseTransferKeywords = listOf(
        "HOUSE FUND",
        "HOME FUND",
        "DOWN PAYMENT",
        "HOUSE HYSA",
        "ALLY BANK TRANSFER",
        "MARCUS TRANSFER",
        "WEALTHFRONT",
        "BETTERMENT",
        "SOFI SAVINGS",
    )

    private val incomeKeywords = listOf(
        "PAYROLL",
        "DIRECT DEP",
        "DIR DEP",
        "ADP ",
        "GUSTO",
        "PAYCHEX",
        "WORKDAY",
        "SALARY",
        "IRS TREAS",
        "TAX REFUND",
        "INTEREST PAID",
        "INTEREST PAYMENT",
        "DIVIDEND",
        "VENMO CASHOUT",
        "ZELLE FROM",
    )

    private val subscriptionKeywords = listOf(
        "NETFLIX",
        "SPOTIFY",
        "HULU",
        "DISNEY+",
        "DISNEY PLUS",
        "HBO",
        "MAX.COM",
        "YOUTUBE",
        "APPLE.COM/BILL",
        "GOOGLE ONE",
        "GOOGLE PLAY",
        "AMAZON PRIME",
        "PRIME VIDEO",
        "AUDIBLE",
        "CHATGPT",
        "OPENAI",
        "ANTHROPIC",
        "CLAUDE.AI",
        "ADOBE",
        "MICROSOFT*365",
        "XBOX",
        "PLAYSTATION",
        "NINTENDO",
        "NYTIMES",
        "PATREON",
        "SUBSTACK",
        "PLANET FITNESS",
        "PELOTON",
        "LA FITNESS",
        "CRUNCH FITNESS",
        "YMCA",
        "ICLOUD",
        "DROPBOX",
    )

    private val rentKeywords = listOf(
        "RENT",
        "APARTMENT",
        "PROPERTY MGMT",
        "BILT",
        "GREYSTAR",
        "AVALON",
        "APPFOLIO",
        "BUILDIUM",
        "RESIDENT PORTAL",
        "MORTGAGE",
        "HOA ",
    )

    private val groceryKeywords = listOf(
        "TRADER JOE",
        "WHOLE FOODS",
        "WHOLEFDS",
        "ALDI",
        "GIANT",
        "WEGMANS",
        "SHOPRITE",
        "ACME",
        "KROGER",
        "PUBLIX",
        "SAFEWAY",
        "SPROUTS",
        "H-E-B",
        "MEIJER",
        "FOOD LION",
        "STOP & SHOP",
        "HANNAFORD",
        "INSTACART",
        "COSTCO WHSE",
        "COSTCO",
        "SAMS CLUB",
        "SAM'S CLUB",
        "BJS WHOLESALE",
        "GROCERY",
        "SUPERMARKET",
        "MARKET BASKET",
    )

    private val utilityKeywords = listOf(
        "PECO",
        "PPL ELECTRIC",
        "CON ED",
        "PG&E",
        "DUKE ENERGY",
        "FIRSTENERGY",
        "NATIONAL GRID",
        "ELECTRIC",
        "WATER DEPT",
        "AMERICAN WATER",
        "AQUA PA",
        "GAS UTIL",
        "UGI UTIL",
        "COMCAST",
        "XFINITY",
        "VERIZON",
        "VZWRLSS",
        "T-MOBILE",
        "AT&T",
        "GOOGLE FI",
        "MINT MOBILE",
        "VISIBLE",
        "SPECTRUM",
    )

    private val transportKeywords = listOf(
        "SHELL",
        "EXXON",
        "MOBIL",
        "SUNOCO",
        "CHEVRON",
        "BP#",
        "WAWA",
        "SHEETZ",
        "ROYAL FARMS",
        "LUKOIL",
        "COSTCO GAS",
        "EZPASS",
        "E-ZPASS",
        "SEPTA",
        "MTA",
        "AMTRAK",
        "UBER TRIP",
        "LYFT",
        "PARKING",
        "PARKOBILE",
        "PARKMOBILE",
        "JIFFY LUBE",
        "FIRESTONE",
        "PEP BOYS",
        "AUTOZONE",
        "GEICO",
        "PROGRESSIVE",
        "STATE FARM",
        "ALLSTATE",
        "LIBERTY MUTUAL",
    )

    private val debtKeywords = listOf(
        "STUDENT LN",
        "NELNET",
        "AIDVANTAGE",
        "MOHELA",
        "EDFINANCIAL",
        "AUTO FINANCE",
        "TOYOTA FIN",
        "HONDA FIN",
        "FORD CREDIT",
        "ALLY AUTO",
        "CHASE AUTO",
        "LOAN PYMT",
        "PERSONAL LOAN",
    )

    private val diningKeywords = listOf(
        "STARBUCKS",
        "DUNKIN",
        "CHIPOTLE",
        "DOORDASH",
        "DD *DOORDASH",
        "UBER EATS",
        "UBEREATS",
        "GRUBHUB",
        "CHICK-FIL-A",
        "PANERA",
        "MCDONALD",
        "WENDY'S",
        "TACO BELL",
        "BURGER KING",
        "SWEETGREEN",
        "CAVA",
        "SHAKE SHACK",
        "FIVE GUYS",
        "JERSEY MIKE",
        "SUBWAY",
        "DOMINO'S",
        "PIZZA",
        "COFFEE",
        "CAFE",
        "ESPRESSO",
        "BAKERY",
        "BAGEL",
        "DINER",
        "BISTRO",
        "GRILL",
        "TAVERN",
        "BREWERY",
        "RESTAURANT",
        "SUSHI",
        "THAI",
        "TAQUERIA",
    )

    private val shoppingKeywords = listOf(
        "AMAZON",
        "AMZN",
        "TARGET",
        "WAL-MART",
        "WALMART",
        "WM SUPERCENTER",
        "BEST BUY",
        "HOME DEPOT",
        "LOWE'S",
        "LOWES",
        "IKEA",
        "APPLE STORE",
        "NIKE",
        "NORDSTROM",
        "TJ MAXX",
        "MARSHALLS",
        "HOMEGOODS",
        "ROSS STORES",
        "OLD NAVY",
        "GAP ",
        "ETSY",
        "EBAY",
        "CHEWY",
        "PETSMART",
        "PETCO",
        "CVS",
        "WALGREENS",
        "RITE AID",
        "SEPHORA",
        "ULTA",
        "DOLLAR TREE",
    )

    private val funKeywords = listOf(
        "AMC ",
        "REGAL",
        "FANDANGO",
        "TICKETMASTER",
        "STUBHUB",
        "SEATGEEK",
        "AIRBNB",
        "VRBO",
        "MARRIOTT",
        "HILTON",
        "HYATT",
        "EXPEDIA",
        "DELTA AIR",
        "AMERICAN AIR",
        "UNITED AIR",
        "SOUTHWEST",
        "STEAM GAMES",
        "STEAMPOWERED",
        "BOWLING",
        "GOLF",
        "TOPGOLF",
        "MUSEUM",
    )

    fun classify(
        rawDescription: String,
        signedAmount: Double, // negative = outflow/expense, positive = inflow/credit
        accountType: String = "CHECKING",
        bankProvidedCategory: String = "",
    ): ClassifiedTransaction {
        val upper = rawDescription.uppercase(Locale.US).trim()
        val bankCatUpper = bankProvidedCategory.uppercase(Locale.US).trim()
        val cleanName = cleanMerchantName(rawDescription)

        // 1. Detect internal credit-card bill payment transfers so they don't double-count!
        if (internalCardPaymentKeywords.any { upper.contains(it) }) {
            return ClassifiedTransaction(
                cleanTitle = cleanName,
                type = "IGNORE_TRANSFER",
                categoryId = "transfer",
                isSubscriptionCandidate = false,
            )
        }

        // 2. Detect explicit transfers to House Savings / HYSA
        if (houseTransferKeywords.any { upper.contains(it) } && accountType != "HOUSE_HYSA" && signedAmount < 0) {
            return ClassifiedTransaction(
                cleanTitle = cleanName,
                type = "HOUSE_DEPOSIT",
                categoryId = "house_fund",
                isSubscriptionCandidate = false,
            )
        }

        // 3. Inflows / Credits
        if (signedAmount > 0.0) {
            if (accountType == "HOUSE_HYSA") {
                return ClassifiedTransaction(
                    cleanTitle = cleanName,
                    type = "HOUSE_DEPOSIT",
                    categoryId = "house_fund",
                    isSubscriptionCandidate = false,
                )
            }
            if (accountType == "CREDIT_CARD") {
                // On a credit card, a positive inflow that isn't a card payment is usually a merchant refund;
                // ignore payment credits so we don't treat card payments as paycheck income.
                if (upper.contains("PAYMENT") || upper.contains("THANK YOU") || upper.contains("AUTOPAY")) {
                    return ClassifiedTransaction(cleanName, "IGNORE_TRANSFER", "transfer", false)
                }
            }
            if (incomeKeywords.any { upper.contains(it) } || accountType == "CHECKING") {
                return ClassifiedTransaction(
                    cleanTitle = cleanName,
                    type = "INCOME",
                    categoryId = "income",
                    isSubscriptionCandidate = false,
                )
            }
        }

        // 4. Outflows / Expenses
        val isSub = subscriptionKeywords.any { upper.contains(it) }
        val categoryId = when {
            isSub -> "cat_subscriptions"
            rentKeywords.any { upper.contains(it) } -> "cat_rent"
            debtKeywords.any { upper.contains(it) } -> "cat_debt"
            groceryKeywords.any { upper.contains(it) } || bankCatUpper.contains("GROCER") -> "cat_groceries"
            utilityKeywords.any { upper.contains(it) } || bankCatUpper.contains("UTIL") -> "cat_utilities"
            diningKeywords.any { upper.contains(it) } || rawDescription.uppercase(Locale.US).startsWith("TST*") ||
                bankCatUpper.contains("FOOD") || bankCatUpper.contains("DINING") || bankCatUpper.contains("RESTAURANT") -> "cat_dining"
            transportKeywords.any { upper.contains(it) } || bankCatUpper.contains("GAS") ||
                bankCatUpper.contains("AUTO") || bankCatUpper.contains("TRAVEL") -> "cat_transport"
            funKeywords.any { upper.contains(it) } || bankCatUpper.contains("ENTERTAIN") -> "cat_fun"
            shoppingKeywords.any { upper.contains(it) } || bankCatUpper.contains("SHOP") || bankCatUpper.contains("MERCHANDISE") -> "cat_shopping"
            else -> "cat_shopping"
        }

        return ClassifiedTransaction(
            cleanTitle = cleanName,
            type = "EXPENSE",
            categoryId = categoryId,
            isSubscriptionCandidate = isSub,
        )
    }

    fun classifyCategory(rawDescription: String): String {
        val res = classify(rawDescription = rawDescription, signedAmount = -10.0)
        return if (res.type == "EXPENSE") res.categoryId else "cat_shopping"
    }

    fun cleanMerchantName(raw: String): String {
        var s = raw.trim()
        for (prefix in noisePrefixes) {
            if (s.uppercase(Locale.US).startsWith(prefix)) {
                s = s.substring(prefix.length).trim()
            }
        }
        // Strip trailing store numbers / long card auth tails like "#4829" or "00000412"
        s = s.replace(Regex("""\s+#\d+.*$"""), "")
            .replace(Regex("""\s+\d{5,}.*$"""), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
        if (s.isBlank()) return raw.trim().ifBlank { "Transaction" }
        // Title-case if ALL CAPS
        return if (s == s.uppercase(Locale.US) && s.length > 3) {
            s.lowercase(Locale.US).split(" ").joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
            }
        } else {
            s
        }
    }

    fun buildDedupeSyncId(
        accountKey: String,
        dateIso: String,
        amountAbs: Double,
        rawTitle: String,
        explicitBankId: String = "",
    ): String {
        if (explicitBankId.isNotBlank()) {
            return "bank_${accountKey}_${explicitBankId.trim()}"
        }
        val normalized = "${accountKey}|${dateIso}|${String.format(Locale.US, "%.2f", amountAbs)}|${rawTitle.trim().uppercase(Locale.US).take(32)}"
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        val hex = digest.take(10).joinToString("") { "%02x".format(it) }
        return "hash_$hex"
    }
}
