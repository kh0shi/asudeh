package ir.asudehapp.sms.classifier

import ir.asudehapp.sms.model.Addresses
import ir.asudehapp.sms.model.Category
import ir.asudehapp.sms.model.Confidence
import ir.asudehapp.sms.model.DetectedLink
import ir.asudehapp.sms.model.Evidence
import ir.asudehapp.sms.model.MessageInput
import ir.asudehapp.sms.model.Reason
import ir.asudehapp.sms.model.ReasonCode
import ir.asudehapp.sms.model.SenderKind
import ir.asudehapp.sms.model.Verdict
import ir.asudehapp.sms.persian.PersianText

/**
 * «این پیامک چیست». تابع خالص است: فقط محتوا و سرشماره را می‌بیند و هیچ اطلاعی
 * از `Allowlist`، `Blocklist` یا تنظیمات کاربر ندارد (D29). تصمیم «کجا برود»
 * کار [Router] است.
 */
class Classifier(private val rules: CompiledRulePack) {

    constructor() : this(CompiledRulePack.bundled())

    fun classify(input: MessageInput): Verdict {
        val text = PersianText.normalize(input.body)
        val address = Addresses.normalize(input.address)
        val senderKind = Addresses.kindOf(input.address)
        val links = LinkGuard.extract(input.body)

        // فرستندهٔ آشنا: مخاطب ذخیره‌شده، یا شماره‌ای که کاربر خودش به آن پیامک
        // داده است. «نهاد» با «فرستندهٔ آشنا» فرق دارد: دوستی که لینک بانک را
        // فوروارد می‌کند جعل سرشماره نیست.
        val familiarSender = input.isKnownContact || input.hasReplied

        // لینکِ ناشناس در پیامکی که طعمهٔ کلاهبرداری هم دارد («برنده شدید»،
        // «کلیک کنید») و از فرستندهٔ آشنا نیست، هشدار می‌گیرد؛ تنها لینکِ ناشناس نه.
        val baited = !familiarSender && rules.scamBait.matches(text)

        // ۱. فیشینگ، فقط با شاهد ساختاری (اصل ۴). هیچ امتیاز احتمالی اینجا دخالت نمی‌کند.
        phishing(text, address, senderKind, familiarSender, links)?.let { return it }

        // ۲. رمز یکبار مصرف: مستقل از هر چیز دیگری تشخیص داده می‌شود (ADR-0006).
        //    لینکِ ناشناس در پیامک رمز یکبار یا بانکی هشدار می‌گیرد؛ این دقیقاً
        //    الگوی رایج پیامک جعلی بانکی است (`LinkGuard`، اصل ۵ استثنا). اینجا
        //    فرستندهٔ آشنا هشدار را خاموش نمی‌کند: بانک واقعی در پیامک تراکنش
        //    لینک ناشناس نمی‌فرستد.
        otp(text, links)?.let { return it.withRisk(links, unknownLinkIsRisk = true) }

        // ۳. بانکی
        bank(text, links)?.let { return it.withRisk(links, unknownLinkIsRisk = true) }

        // ۴. تبلیغاتی
        promo(text, address, senderKind)?.let { return it.withRisk(links, unknownLinkIsRisk = baited) }

        // ۵. خدماتی
        if (rules.service.matches(text)) {
            return Verdict(
                category = Category.SERVICE,
                confidence = Confidence.MEDIUM,
                reason = Reason(ReasonCode.SERVICE_PATTERN, listOfNotNull(rules.service.firstHit(text))),
                links = links,
            ).withRisk(links, unknownLinkIsRisk = baited)
        }

        // ۶. پیامک از آدم واقعی
        if (senderKind == SenderKind.MOBILE || input.isKnownContact) {
            return Verdict(
                category = Category.PERSONAL,
                confidence = Confidence.MEDIUM,
                reason = Reason(
                    if (input.isKnownContact) ReasonCode.KNOWN_CONTACT else ReasonCode.PERSONAL_NUMBER,
                ),
                links = links,
            ).withRisk(links, unknownLinkIsRisk = baited)
        }

        // ۷. در شک، نشان بده (اصل ۲).
        return Verdict(
            category = Category.UNKNOWN,
            confidence = Confidence.LOW,
            reason = Reason(ReasonCode.NOT_SURE),
            links = links,
        ).withRisk(links, unknownLinkIsRisk = baited)
    }

    private fun phishing(
        text: String,
        address: String,
        senderKind: SenderKind,
        isFamiliarSender: Boolean,
        links: List<DetectedLink>,
    ): Verdict? = rules.brands
        .asSequence()
        .filter { it.isMentionedIn(text) }
        .mapNotNull { brand ->
            // لینکی که خودش دامنهٔ رسمی همین نهاد است (مثلاً mymci.ir برای همراه
            // اول) جعل نیست، حتی اگر شبیه دامنهٔ رسمی دیگرِ همان نهاد باشد.
            val offBrandLinks = links.filterNot { brand.isOfficialHost(it.host) }
            domainSpoof(brand, offBrandLinks, links)
                ?: if (!isFamiliarSender && offBrandLinks.isNotEmpty()) {
                    senderSpoof(brand, text, address, senderKind, links)
                } else {
                    null
                }
        }
        .firstOrNull()

    /** جعل دامنه: پیامک از نهاد X حرف می‌زند و لینکی دارد که شبیه دامنهٔ رسمی X است ولی خودش نیست. */
    private fun domainSpoof(
        brand: CompiledBrand,
        offBrandLinks: List<DetectedLink>,
        links: List<DetectedLink>,
    ): Verdict? {
        for (link in offBrandLinks) {
            val official = brand.domains.firstOrNull { LinkGuard.isLookalike(link.host, it) }
            if (official != null) {
                return phishVerdict(
                    Evidence.DomainSpoof(brand.brand.name, link.displayHost, official),
                    ReasonCode.DOMAIN_SPOOF,
                    listOf(brand.brand.name, link.displayHost, official),
                    links,
                )
            }
        }
        return null
    }

    /**
     * جعل سرشماره: نهادی که سرشمارهٔ رسمی دارد، از یک خط شخصی پیامک با لینک غیررسمی
     * نمی‌فرستد. دوستی که لینک رسمی بانک را فرستاده، یا مخاطب ذخیره‌شده، جعل نیست (D31).
     *
     * «نام نهاد + لینک غیررسمی» به‌تنهایی شاهد نیست: پیامک اپراتور از سرشماره‌های حرفی
     * بی‌شمار می‌آید و فروشگاه هم می‌نویسد «به حساب بانک ... واریز کنید». پس دو شرط دیگر
     * لازم است: نهاد پرخطر باشد (`sensitive`) و متن هم طعمهٔ کلاهبرداری داشته باشد.
     */
    private fun senderSpoof(
        brand: CompiledBrand,
        text: String,
        address: String,
        senderKind: SenderKind,
        links: List<DetectedLink>,
    ): Verdict? {
        if (!brand.isSensitive) return null
        val hasOfficialSenders = brand.senders.isNotEmpty() || brand.senderIds.isNotEmpty()
        val suspiciousSender = senderKind == SenderKind.MOBILE || senderKind == SenderKind.ALPHANUMERIC
        val fromUnknownSender = hasOfficialSenders && suspiciousSender && !brand.isOfficialSender(address)
        return if (fromUnknownSender && rules.scamBait.matches(text)) {
            phishVerdict(
                Evidence.SenderSpoof(brand.brand.name, address),
                ReasonCode.SENDER_SPOOF,
                listOf(brand.brand.name, address),
                links,
            )
        } else {
            null
        }
    }

    private fun phishVerdict(
        evidence: Evidence,
        code: ReasonCode,
        args: List<String>,
        links: List<DetectedLink>,
    ) = Verdict(
        category = Category.PHISHING,
        confidence = Confidence.HIGH,
        reason = Reason(code, args),
        evidence = evidence,
        risk = true,
        links = links,
    )

    /**
     * رمز یکبار از دو راه شناخته می‌شود: کلیدواژه («کد تایید»، «رمز پویا»)، و
     * شکلِ خودِ رمز — «رمز/کد» و بعد عددی که کاملاً رقم است ([OneTimeCode]).
     * راه دوم لازم است چون پیامک رمز پویای بانک هیچ‌کدام از کلیدواژه‌ها را
     * ندارد و فقط می‌نویسد «خريد / مبلغ … / رمز ۰۸۱۷۷۱».
     */
    private fun otp(text: String, links: List<DetectedLink>): Verdict? {
        val keyword = rules.otp.firstHit(text)
        val shaped = OneTimeCode.find(text, rules.codeNotOtp)
        if (keyword == null && shaped == null) return null
        val hasCode = shaped != null || OTP_CODE.containsMatchIn(text)
        return Verdict(
            category = Category.OTP,
            confidence = if (hasCode) Confidence.HIGH else Confidence.MEDIUM,
            reason = Reason(ReasonCode.OTP_PATTERN, listOfNotNull(keyword)),
            links = links,
        )
    }

    private fun bank(text: String, links: List<DetectedLink>): Verdict? {
        val bankHits = rules.bank.hits(text)
        if (bankHits == 0) return null
        val hasAmount = rules.amount.matches(text)
        val promoStrong = rules.promoStrong.hits(text)
        val transaction = rules.bankTransaction.matches(text)

        // تبلیغ وام و بیمه، یا تبلیغی که قیمت دارد، «بانکی» نیست. فقط نشانهٔ
        // قطعی تراکنش آن را بانکی می‌کند، و حتی آن‌وقت هم اطمینان بالا نمی‌گیرد
        // تا نتواند از `Blocklist` رد شود (ADR-0006 بند ۲).
        if (promoStrong > 0 && !transaction) return null

        val confident = hasAmount && transaction && bankHits >= 2 && promoStrong == 0
        return Verdict(
            category = Category.BANK,
            confidence = if (confident) Confidence.HIGH else Confidence.MEDIUM,
            reason = Reason(ReasonCode.BANK_PATTERN, listOfNotNull(rules.bank.firstHit(text))),
            links = links,
        )
    }

    private fun promo(text: String, address: String, senderKind: SenderKind): Verdict? {
        // سرشماره‌ای که در `RulePack` صراحتاً «فقط تبلیغ می‌فرستد» علامت خورده
        // (`BaIrancell`): هر پیامکش تبلیغ است و به کلیدواژه نیازی نیست. برخلاف
        // `AdLine` که حدسِ محدودهٔ عددی است، این فهرست دستی و قطعی است. رمز
        // یکبار و پیامک بانکی پیش از این نقطه جدا شده‌اند، پس از دست نمی‌روند.
        if (rules.isPromoSender(address)) {
            return Verdict(
                category = Category.PROMO,
                confidence = Confidence.HIGH,
                reason = Reason(ReasonCode.PROMO_SENDER),
            )
        }

        val strong = rules.promoStrong.hits(text)
        val weak = rules.promo.hits(text)
        val score = strong * 2 + weak
        val bayes = bayesScore(text)
        val bayesSaysPromo = bayes >= rules.bayes.threshold

        if (score == 0 && !bayesSaysPromo) return null

        val isAdLine = senderKind == SenderKind.AD_LINE
        val confidence = when {
            // Bayes به‌تنهایی فقط برای خطوط انبوه می‌تواند پیامکی را پنهان کند (D32 ب).
            isAdLine && (score >= 2 || bayesSaysPromo) -> Confidence.HIGH
            score >= 4 -> Confidence.HIGH
            score >= 2 -> Confidence.MEDIUM
            else -> Confidence.LOW
        }
        val code = if (isAdLine) ReasonCode.AD_LINE_AND_PROMO_WORDS else ReasonCode.PROMO_WORDS
        val hit = rules.promoStrong.firstHit(text) ?: rules.promo.firstHit(text)
        return Verdict(
            category = Category.PROMO,
            confidence = confidence,
            reason = Reason(code, listOfNotNull(hit)),
        )
    }

    /** مدل از پیش آموزش‌دیده؛ روی گوشی آموزش نمی‌بیند (D32 ب). */
    internal fun bayesScore(normalizedText: String): Double {
        var score = rules.bayes.bias
        for ((token, weight) in rules.bayes.weights) {
            if (normalizedText.contains(token)) score += weight
        }
        return score
    }

    /**
     * نشانهٔ مشکوک بدون `Evidence` (اصل ۴). پیامک در `Inbox` می‌ماند، ولی با
     * هشدار و بدون لینک فعال.
     *
     * لینکِ ناشناس به‌تنهایی نشانهٔ کلاهبرداری نیست: بیشتر لینک‌های پیامک
     * (فروشگاه، دوست، سازمان) دامنه‌ای دارند که فهرست ما نمی‌شناسد. برای همین
     * فقط دو حالت هشدار می‌گیرد، و در هر دو شاهد دربارهٔ خودِ لینک است:
     *
     * ۱. لینکی که خودش را جعل کرده (punycode یا نویسهٔ شبیه‌هم) همیشه هشدار
     *    می‌گیرد، حتی از مخاطب؛ چون شاید خود او هم فریب خورده باشد.
     * ۲. لینکِ ناشناس همراه شاهد دوم ([unknownLinkIsRisk]): پیامک رمز یکبار یا
     *    بانکی است، یا متن طعمهٔ کلاهبرداری دارد و فرستنده آشنا نیست.
     *
     * «شناختن» یعنی میزبان در [RulePack.knownHosts] یا از دامنه‌های رسمی یک
     * `Brand` است. لینکِ ناشناس در پیامک دیگر فقط در برگهٔ لینک با دامنهٔ واقعی
     * نشان داده می‌شود و پیش از باز شدن تأیید می‌خواهد.
     */
    private fun Verdict.withRisk(links: List<DetectedLink>, unknownLinkIsRisk: Boolean): Verdict {
        if (risk) return this
        val unknownLinks = links.filterNot { rules.isKnownHost(it.host) }
        val disguised = unknownLinks.any { it.isPunycode || it.hasConfusableChars }
        val risky = disguised || (unknownLinkIsRisk && unknownLinks.isNotEmpty())
        return if (risky) {
            copy(
                risk = true,
                reason = Reason(ReasonCode.SUSPICIOUS_LINK, listOfNotNull(unknownLinks.firstOrNull()?.displayHost)),
                links = links,
            )
        } else {
            this
        }
    }

    private companion object {
        /** کد چهار تا هشت رقمی که در پیامک رمز یکبار مصرف هست. */
        val OTP_CODE = Regex("""(?<!\d)\d{4,8}(?!\d)""")
    }
}
