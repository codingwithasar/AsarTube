package io.github.aedev.flow.data.local

import io.github.aedev.flow.data.model.Video

object AdultContentFilter {
    private val blockedPattern = Regex(
        "\\b(porn|xxx|nsfw|hentai|xvideos|xnxx|pornhub|onlyfans|brazzers|chaturbate|camgirl|nude|nudes|naked|sex\\s?video|hot\\s?sexy|18\\+|adult\\s?only|erotic|stripper|boobs|pussy|dick|cock|fuck|milf|bdsm|jav|uncensored\\s?adult|desisex|bhabhi\\s?hot|ullu\\s?hot|kooku\\s?hot)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val blockedReligionLatinPattern = Regex(
        "\\b(hindu|hindus|hinduism|hindutva|sanatan|sanatani|sanatan\\s?dharma|bhajan|bhajans|aarti|arti|chalisa|mantra|mantras|stotra|stotram|katha|pravachan|satsang|kirtan|sankirtan|shloka|shlok|jaap|puja|pooja|havan|yagna|yagya|vrat|mandir|temple|bhagwat|bhagavad|bhagvad|geeta|gita|ramayan|ramayana|mahabharat|mahabharata|puran|purana|upanishad|vedas|rigveda|navratri|janmashtami|shivratri|mahashivratri|ramnavami|ram\\s?navami|hanuman|bajrangbali|bajrang\\s?bali|mahadev|mahakal|bholenath|shiva|shiv\\s?ji|shiv\\s?tandav|shiv\\s?bhajan|shiv\\s?puran|shankar\\s?ji|ganesh|ganesha|ganpati|vinayak|krishna|kanha|kanhaiya|radha|radhe|shyam\\s?baba|khatu\\s?shyam|govind\\s?hare|gopala|vishnu|narayan\\s?ji|lakshmi|laxmi\\s?mata|durga|ma\\s?durga|maa\\s?durga|kali\\s?mata|maa\\s?kali|parvati|saraswati|sita\\s?ram|siya\\s?ram|jai\\s?shri\\s?ram|jai\\s?shree\\s?ram|jai\\s?sri\\s?ram|shri\\s?ram|shree\\s?ram|lord\\s?ram|ram\\s?ji|ram\\s?mandir|ram\\s?bhajan|ram\\s?katha|ram\\s?lalla|har\\s?har\\s?mahadev|om\\s?namah\\s?shivay|om\\s?namah\\s?shivaya|hare\\s?krishna|hare\\s?rama|radhe\\s?radhe|jai\\s?mata\\s?di|jai\\s?bajrangbali|jai\\s?hanuman|jai\\s?shree\\s?krishna|jai\\s?shri\\s?krishna|jai\\s?bholenath|bageshwar|dhirendra\\s?shastri|premanand|pradeep\\s?mishra|aniruddhacharya|jaya\\s?kishori|devkinandan|morari\\s?bapu|iskcon|vrindavan|ayodhya\\s?mandir|kedarnath|badrinath|kashi\\s?vishwanath|tirupati\\s?balaji|salasar\\s?balaji|vaishno\\s?devi|amarnath|somnath|jyotirling|jyotirlinga|bhagwan|devi\\s?maa|mata\\s?rani|pandit\\s?ji|pujari|hari\\s?om|om\\s?shanti|surya\\s?namaskar|gayatri\\s?mantra|maha\\s?mrityunjaya|sundarkand|sunderkand|ramcharitmanas|garuda\\s?puran|tulsi\\s?vivah|ekadashi|purnima\\s?vrat|chhath\\s?puja|karwa\\s?chauth|diwali\\s?puja|lakshmi\\s?puja|durga\\s?puja|ganesh\\s?chaturthi|sawan\\s?somvar|kanwar\\s?yatra|kumbh\\s?mela|mahakumbh|t-series\\s?bhakti|bhakti|bhaktisagar|shemaroo\\s?bhakti|sanskar\\s?tv|aastha\\s?tv)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val blockedReligionDevanagariPattern = Regex(
        "(भजन|आरती|चालीसा|मंत्र|स्त्रोत|स्तोत्र|कथा|प्रवचन|सत्संग|कीर्तन|संकीर्तन|श्लोक|पूजा|हवन|यज्ञ|व्रत|मंदिर|भागवत|भगवद|गीता|रामायण|महाभारत|पुराण|उपनिषद|सनातन|हिंदू|हिन्दू|हिंदुत्व|नवरात्रि|जन्माष्टमी|शिवरात्रि|महाशिवरात्रि|रामनवमी|हनुमान|बजरंगबली|महादेव|महाकाल|भोलेनाथ|शिवजी|शिव\\s?तांडव|शंकर\\s?जी|गणेश|गणपति|कृष्ण|कान्हा|कन्हैया|राधा|राधे|खाटू\\s?श्याम|श्याम\\s?बाबा|विष्णु|नारायण|लक्ष्मी|दुर्गा|काली\\s?माता|पार्वती|सरस्वती|सीताराम|सियाराम|जय\\s?श्री\\s?राम|श्री\\s?राम|राम\\s?मंदिर|राम\\s?लला|हर\\s?हर\\s?महादेव|ओम\\s?नमः\\s?शिवाय|ॐ\\s?नमः\\s?शिवाय|हरे\\s?कृष्ण|जय\\s?माता\\s?दी|बागेश्वर|धीरेंद्र\\s?शास्त्री|प्रेमानंद|प्रदीप\\s?मिश्रा|अनिरुद्धाचार्य|जया\\s?किशोरी|देवकीनंदन|मोरारी\\s?बापू|वृंदावन|अयोध्या\\s?मंदिर|केदारनाथ|बद्रीनाथ|काशी\\s?विश्वनाथ|तिरुपति|बालाजी|वैष्णो\\s?देवी|अमरनाथ|सोमनाथ|ज्योतिर्लिंग|भगवान|माता\\s?रानी|भक्ति|सुंदरकांड|रामचरितमानस|गायत्री\\s?मंत्र|एकादशी|छठ\\s?पूजा|करवा\\s?चौथ|कांवड़|महाकुंभ|कुंभ\\s?मेला|आस्था\\s?टीवी|संस्कार\\s?टीवी)",
    )

    private fun isBlockedText(text: String): Boolean =
        blockedPattern.containsMatchIn(text) ||
            blockedReligionLatinPattern.containsMatchIn(text) ||
            blockedReligionDevanagariPattern.containsMatchIn(text)

    fun isAllowed(title: String?, channelName: String? = null): Boolean {
        if (!title.isNullOrBlank() && isBlockedText(title)) return false
        if (!channelName.isNullOrBlank() && isBlockedText(channelName)) return false
        return true
    }

    fun isAllowed(video: Video): Boolean = isAllowed(video.title, video.channelName)
}
