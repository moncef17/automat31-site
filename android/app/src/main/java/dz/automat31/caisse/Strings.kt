package dz.automat31.caisse

object Tr {
    var ar = false

    private val fr = mapOf(
        "app" to "Caisse", "uM" to "M", "uDA" to "DA",
        "cashL" to "Caisse (argent liquide)", "inCars" to "Dans les voitures", "owedL" to "On me doit", "debtL" to "Je dois",
        "worthL" to "Patrimoine total", "worthS" to "caisse + voitures + dettes", "netL" to "Bénéfice net",
        "soldL" to "Voitures vendues", "rentL" to "Locations", "expL" to "Dépenses générales", "expS" to "flexy, pub, divers…",
        "recentH" to "Derniers mouvements", "addCar" to "+ Nouvelle voiture", "addPer" to "+ Nouvelle personne",
        "search" to "Chercher (flexy, i10, Taj…)", "navHome" to "Accueil", "navCars" to "Voitures", "navPeople" to "Personnes",
        "navJournal" to "Journal", "amountL" to "Montant", "carL" to "Voiture", "perL" to "Personne", "dateL" to "Date",
        "detailL" to "Détail", "save" to "Enregistrer", "del" to "Supprimer", "yearL" to "Année", "kmL" to "Kilométrage",
        "askL" to "Prix affiché (M)", "buyL" to "Prix d’achat (M)", "buyDL" to "Date d’achat", "rentQ" to "En location aussi ?",
        "no" to "Non", "yes" to "Oui", "noteL" to "Note", "nameL" to "Nom", "editName" to "Modifier le nom",
        "t_achat" to "Achat voiture", "t_frais" to "Frais voiture", "t_vente" to "Vente voiture", "t_location" to "Location",
        "t_part" to "Ma part du gain", "t_depense" to "Dépense", "t_gain" to "Gain / entrée", "t_donne" to "Prêté / donné à…",
        "t_recu" to "Rendu / reçu de…", "t_doit" to "Il me doit (sans argent)", "t_dois" to "Je lui dois (sans argent)",
        "t_depart" to "Solde de départ", "t_histo" to "Bénéfice passé",
        "mil" to "M", "da" to "DA", "dateQ" to "date ?", "noDate" to "Sans date", "euros" to "Euros", "outside" to "Argent dehors",
        "pMonth" to "Ce mois", "pYear" to "Cette année", "pAll" to "Tout", "ofGains" to "dont gains ",
        "netS" to "ventes + locations − dépenses", "emptyHome" to "Aucun mouvement. Touchez + pour commencer.",
        "fStock" to "En stock", "fSold" to "Vendues", "fAll" to "Toutes", "soldOn" to "Vendue le ", "cost" to "Coût ",
        "shownAt" to "affichée ", "tagRent" to "location", "tagSold" to "vendue", "tagShared" to "à plusieurs",
        "noCars" to "Aucune voiture ici.", "owesYou" to "Vous doit", "youOwe" to "Vous lui devez", "nothing" to "Rien en cours",
        "settled" to "Soldé ✓ il ne doit plus rien", "noPeople" to "Ajoutez les personnes avec qui vous avez des comptes.",
        "jAll" to "Tout", "jCars" to "Voitures", "jRent" to "Locations", "jExp" to "Dépenses", "jPeople" to "Personnes",
        "jHisto" to "Bénéfices passés", "nothingShow" to "Rien à afficher.",
        "toastBad" to "Montant invalide", "chooseCar" to "Choisissez la voiture", "choosePer" to "Choisissez la personne",
        "saved" to "Enregistré", "deleted" to "Supprimé", "carName" to "Nom de la voiture ?", "confirm" to "Confirmer ?",
        "confirmAll" to "Supprimer + ses mouvements ?", "choose" to "— choisir —", "soldTag" to " (vendue)",
        "newMove" to "Nouveau mouvement", "edit" to "Modifier", "newCar" to "Nouvelle voiture", "editCar" to "Modifier la voiture",
        "newPer" to "Nouvelle personne", "costTotal" to "Coût total", "sold" to "Vendue", "ask" to "Prix affiché",
        "profit" to "Bénéfice", "margin" to "Marge prévue", "rents" to "Locations", "addFrais" to "+ Frais",
        "addLoc" to "+ Location", "addAchat" to "+ Achat", "sell" to "Vendre", "addVente" to "+ Vente",
        "editCard" to "Modifier la fiche", "noCarMoves" to "Aucun mouvement pour cette voiture.", "km" to "km",
        "balance" to "Solde", "lent" to "Total prêté", "repaid" to "Total rendu", "iGave" to "J’ai prêté / donné",
        "iGot" to "Il m’a rendu", "heOwes" to "Il me doit (sans argent)", "iOwe" to "Je lui dois (sans argent)",
        "inDays" to "en ", "since" to "depuis ", "profitW" to "bénéfice", "marginW" to "marge prévue", "gainsW" to "mes gains",
        "totProfit" to "Bénéfice total", "avgProfit" to "Bénéfice moyen", "avgDur" to "Durée moyenne",
        "durSold" to "Durée (achat → vente)", "durStock" to "En stock depuis", "noBuyDate" to "date d’achat manquante",
        "totRent" to "Total avec locations", "profitPlusRent" to "bénéfice + locations", "marginPlusRent" to "marge + locations",
        "sharedQ" to "Investissement avec des associés ?", "yesShared" to "Oui, à plusieurs", "totalL" to "Prix total (M)",
        "partsL" to "Gains partagés en", "partnersL" to "Associés", "myShareL" to "Ma part investie (M)",
        "partsGot" to "Mes gains reçus", "perMonth" to "Gain moyen / mois", "saleShare" to "Ma part de la vente",
        "resaleShare" to "Ma part si on vend", "setAsk" to "mettez un prix affiché", "finalRes" to "Résultat final",
        "finalSub" to "gains + vente − mise", "recovered" to "Déjà récupéré", "addPart" to "+ Ma part du gain",
        "sellShare" to "Vendre (ma part)", "myShareW" to "Ma part ",
        "rateL" to "Taux : 1 € = combien de DA ?", "eurToDa" to "ajouté à la caisse en dinars", "needRate" to "Entrez le taux de l’euro",
        "adjBtn" to "Corriger ma caisse", "adjHelp" to "Comptez l’argent liquide que vous avez vraiment aujourd’hui. L’app règle le solde de départ pour que la caisse soit juste.",
        "adjL" to "Argent liquide aujourd’hui (M)", "negNote" to "Caisse négative : il manque votre solde de départ. Touchez « Corriger ma caisse ».",
        "backupH" to "Sauvegarde", "bkExp" to "Exporter", "bkImp" to "Importer",
        "bkNever" to "Vos comptes sont gardés dans ce téléphone. Exportez une sauvegarde chaque semaine (WhatsApp, Drive…) pour ne rien perdre.",
        "bkDone" to "Sauvegarde créée", "bkBad" to "Fichier de sauvegarde invalide",
    )

    private val arMap = mapOf(
        "app" to "الصندوق", "uM" to "مليون", "uDA" to "دج",
        "cashL" to "الصندوق (نقداً)", "inCars" to "في السيارات", "owedL" to "لي عند الناس", "debtL" to "عليّ للناس",
        "worthL" to "رأس المال الإجمالي", "worthS" to "الصندوق + السيارات + الديون", "netL" to "الربح الصافي",
        "soldL" to "سيارات مباعة", "rentL" to "الكراء", "expL" to "مصاريف عامة", "expS" to "فليكسي، إشهار، متفرقات…",
        "recentH" to "آخر العمليات", "addCar" to "+ سيارة جديدة", "addPer" to "+ شخص جديد",
        "search" to "بحث (فليكسي، i10، تاج…)", "navHome" to "الرئيسية", "navCars" to "السيارات", "navPeople" to "الأشخاص",
        "navJournal" to "السجل", "amountL" to "المبلغ", "carL" to "السيارة", "perL" to "الشخص", "dateL" to "التاريخ",
        "detailL" to "التفاصيل", "save" to "حفظ", "del" to "حذف", "yearL" to "السنة", "kmL" to "الكيلومترات",
        "askL" to "السعر المعروض (مليون)", "buyL" to "سعر الشراء (مليون)", "buyDL" to "تاريخ الشراء", "rentQ" to "للكراء أيضاً؟",
        "no" to "لا", "yes" to "نعم", "noteL" to "ملاحظة", "nameL" to "الاسم", "editName" to "تعديل الاسم",
        "t_achat" to "شراء سيارة", "t_frais" to "مصاريف سيارة", "t_vente" to "بيع سيارة", "t_location" to "كراء",
        "t_part" to "حصتي من الربح", "t_depense" to "مصروف", "t_gain" to "ربح / مدخول", "t_donne" to "أقرضت / أعطيت لـ…",
        "t_recu" to "أرجع لي / استلمت من…", "t_doit" to "يدين لي (بدون نقود)", "t_dois" to "أدين له (بدون نقود)",
        "t_depart" to "الرصيد الأولي", "t_histo" to "ربح سابق",
        "mil" to "مليون", "da" to "دج", "dateQ" to "بدون تاريخ", "noDate" to "بدون تاريخ", "euros" to "اليورو", "outside" to "أموال في الخارج",
        "pMonth" to "هذا الشهر", "pYear" to "هذه السنة", "pAll" to "الكل", "ofGains" to "منها أرباح ",
        "netS" to "مبيعات + كراء − مصاريف", "emptyHome" to "لا توجد عمليات. اضغط + للبدء.",
        "fStock" to "في المخزون", "fSold" to "مباعة", "fAll" to "الكل", "soldOn" to "بيعت في ", "cost" to "التكلفة ",
        "shownAt" to "المعروض ", "tagRent" to "كراء", "tagSold" to "مباعة", "tagShared" to "شراكة",
        "noCars" to "لا توجد سيارات هنا.", "owesYou" to "يدين لك", "youOwe" to "تدين له", "nothing" to "لا شيء حالياً",
        "settled" to "تمت التسوية ✓ لا يدين بشيء", "noPeople" to "أضف الأشخاص الذين لديك حسابات معهم.",
        "jAll" to "الكل", "jCars" to "السيارات", "jRent" to "الكراء", "jExp" to "المصاريف", "jPeople" to "الأشخاص",
        "jHisto" to "أرباح سابقة", "nothingShow" to "لا شيء للعرض.",
        "toastBad" to "مبلغ غير صحيح", "chooseCar" to "اختر السيارة", "choosePer" to "اختر الشخص",
        "saved" to "تم الحفظ", "deleted" to "تم الحذف", "carName" to "اسم السيارة؟", "confirm" to "تأكيد الحذف؟",
        "confirmAll" to "حذف مع كل عملياته؟", "choose" to "— اختر —", "soldTag" to " (مباعة)",
        "newMove" to "عملية جديدة", "edit" to "تعديل", "newCar" to "سيارة جديدة", "editCar" to "تعديل السيارة",
        "newPer" to "شخص جديد", "costTotal" to "التكلفة الإجمالية", "sold" to "بيعت بـ", "ask" to "السعر المعروض",
        "profit" to "الربح", "margin" to "الهامش المتوقع", "rents" to "الكراء", "addFrais" to "+ مصاريف",
        "addLoc" to "+ كراء", "addAchat" to "+ شراء", "sell" to "بيع", "addVente" to "+ بيع",
        "editCard" to "تعديل البطاقة", "noCarMoves" to "لا توجد عمليات لهذه السيارة.", "km" to "كم",
        "balance" to "الرصيد", "lent" to "مجموع ما أعطيت", "repaid" to "مجموع ما أرجع", "iGave" to "أقرضت / أعطيت",
        "iGot" to "أرجع لي", "heOwes" to "يدين لي (بدون نقود)", "iOwe" to "أدين له (بدون نقود)",
        "inDays" to "في ", "since" to "منذ ", "profitW" to "الربح", "marginW" to "الهامش المتوقع", "gainsW" to "أرباحي",
        "totProfit" to "إجمالي الربح", "avgProfit" to "متوسط الربح", "avgDur" to "متوسط المدة",
        "durSold" to "المدة (شراء ← بيع)", "durStock" to "في المخزون منذ", "noBuyDate" to "تاريخ الشراء ناقص",
        "totRent" to "الإجمالي مع الكراء", "profitPlusRent" to "الربح + الكراء", "marginPlusRent" to "الهامش + الكراء",
        "sharedQ" to "استثمار مع شركاء؟", "yesShared" to "نعم، مع شركاء", "totalL" to "السعر الإجمالي (مليون)",
        "partsL" to "الربح يقسم على", "partnersL" to "الشركاء", "myShareL" to "حصتي المستثمرة (مليون)",
        "partsGot" to "أرباحي المستلمة", "perMonth" to "متوسط الربح / شهر", "saleShare" to "حصتي من البيع",
        "resaleShare" to "حصتي إذا بعنا", "setAsk" to "أدخل سعراً معروضاً", "finalRes" to "النتيجة النهائية",
        "finalSub" to "الأرباح + البيع − المساهمة", "recovered" to "ما استرجعته", "addPart" to "+ حصتي من الربح",
        "sellShare" to "بيع (حصتي)", "myShareW" to "حصتي ",
        "rateL" to "سعر الصرف: 1 € = كم دج؟", "eurToDa" to "يضاف إلى الصندوق بالدينار", "needRate" to "أدخل سعر اليورو",
        "adjBtn" to "تصحيح الصندوق", "adjHelp" to "احسب النقود التي لديك فعلاً اليوم. التطبيق يضبط الرصيد الأولي ليكون الصندوق صحيحاً.",
        "adjL" to "النقود اليوم (مليون)", "negNote" to "الصندوق سالب: ينقص الرصيد الأولي. اضغط «تصحيح الصندوق».",
        "backupH" to "النسخ الاحتياطي", "bkExp" to "تصدير", "bkImp" to "استيراد",
        "bkNever" to "حساباتك محفوظة في هذا الهاتف. صدّر نسخة احتياطية كل أسبوع (واتساب، درايف…) حتى لا تضيع.",
        "bkDone" to "تم إنشاء النسخة", "bkBad" to "ملف نسخة غير صالح",
    )

    operator fun invoke(k: String): String = (if (ar) arMap[k] else null) ?: fr[k] ?: k

    /** isole un nombre pour qu'il reste dans le bon ordre en arabe */
    fun iso(s: String) = if (ar) "\u2066$s\u2069" else s

    fun days(n: Long) = iso(n.toString()) + if (ar) " يوم" else " jour" + (if (n > 1) "s" else "")
    fun cars(n: Int) = if (ar) "$n سيارة في المخزون" else "$n voiture${if (n > 1) "s" else ""} en stock"
    fun persons(n: Int) = if (ar) "$n أشخاص" else "$n personne${if (n > 1) "s" else ""}"
    fun soldN(n: Int) = if (ar) "$n مباعة" else "$n vendue${if (n > 1) "s" else ""}"
    fun rentN(n: Int) = if (ar) "$n كراء" else "$n location${if (n > 1) "s" else ""}"
    fun upToDate(n: Int) = if (ar) "في هذا الهاتف · $n عملية" else "Sur ce téléphone · $n mouvements"
    fun noPerMoves(n: String) = if (ar) "لا توجد عمليات مع $n." else "Aucun mouvement avec $n."
    fun ofTotal(t: String, p: String) = (if (ar) "من " else "sur ") + t + (if (p.isNotEmpty()) " · $p" else "")
    fun splitIn(n: Int) = if (ar) "الربح يقسم على $n" else "gain partagé en $n"
    fun roi(r: String) = if (ar) "استرجعت $r من مساهمتي" else "$r de ma mise déjà récupérés"
    fun ifSold(t: String) = if (ar) "إذا بيعت بـ $t" else "si vendu $t"
    fun recoveredSub(r: String) = if (ar) "باقي $r لاسترجاع رأس مالي" else "reste $r pour rentrer dans mes frais"
    fun hintSale(p: String) = if (ar) "أدخل حصتك فقط ($p من سعر البيع)." else "Entrez seulement votre part ($p du prix de vente)."
    fun hintPart(n: Int) = if (ar) "حصتك = ربح النقل ÷ $n." else "Votre part = gain du transport ÷ $n."
    fun adjInfo(x: String) = if (ar) "الرصيد الأولي المحسوب: $x" else "Solde de départ calculé : $x"
    fun bkLast(d: String) = if (ar) "آخر نسخة احتياطية: $d. أعد نسخة كل أسبوع." else "Dernière sauvegarde : $d. Pensez à en refaire une chaque semaine."
    fun bkImported(n: Int) = if (ar) "تم استيراد $n عنصر" else "$n éléments importés"
}
