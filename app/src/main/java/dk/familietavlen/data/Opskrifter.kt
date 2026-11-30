package dk.familietavlen.data

/**
 * De 30 indbyggede livretter. Alle mængder er til 4 personer.
 * Ingredienslinjer: "mængde|enhed|navn|kategori" (mængde kan være tom).
 * Kategorien "Basis" (salt, peber, olie, vand) springes som standard over,
 * når madplanen overføres til indkøbslisten.
 */
object Opskrifter {

    data class Opskrift(val navn: String, val minutter: Int, val ingredienser: List<RecipeIngredientEntity>, val trin: List<String>)

    private const val KOED = "Kød og fisk"
    private const val GROENT = "Frugt og grønt"
    private const val MEJERI = "Mejeri"
    private const val KOLONIAL = "Kolonial"
    private const val BROED = "Brød"
    private const val FROST = "Frost"
    const val BASIS = "Basis"

    private fun o(navn: String, minutter: Int, ingredienser: String, trin: String): Opskrift {
        val ing = ingredienser.trim().lines().map { it.trim() }.filter { it.isNotEmpty() }.mapIndexed { i, linje ->
            val d = linje.split("|")
            RecipeIngredientEntity(
                recipeId = 0,
                amount = d[0].trim().replace(",", ".").toDoubleOrNull(),
                unit = d[1].trim(),
                name = d[2].trim(),
                category = d.getOrNull(3)?.trim()?.let { k ->
                    when (k) {
                        "K" -> KOED
                        "G" -> GROENT
                        "M" -> MEJERI
                        "O" -> KOLONIAL
                        "B" -> BROED
                        "F" -> FROST
                        "S" -> BASIS
                        else -> k
                    }
                } ?: KOLONIAL,
                sortOrder = i,
            )
        }
        return Opskrift(navn, minutter, ing, trin.trim().lines().map { it.trim() }.filter { it.isNotEmpty() })
    }

    val alle: List<Opskrift> = listOf(
        o(
            "Frikadeller med kartofler og brun sovs", 60,
            """
            500|g|hakket svine- og kalvekød|K
            1|stk|løg|G
            1|stk|æg|M
            3|spsk|hvedemel|O
            1|dl|mælk|M
            1|tsk|salt|S
            0,5|tsk|peber|S
            40|g|smør|M
            1|kg|kartofler|G
            1|stk|bouillonterning|O
            1|dl|madlavningsfløde|M
            1|tsk|kulør|O
            """,
            """
            Riv eller hak løget fint, og rør det sammen med kød, æg, mel, mælk, salt og peber. Lad farsen hvile 15 minutter.
            Skræl kartoflerne og kog dem i letsaltet vand i ca. 20 minutter.
            Form frikadeller med en ske og steg dem i smør på en pande ca. 5 minutter på hver side, til de er gennemstegte.
            Tag frikadellerne af panden. Hæld 4 dl vand og bouillonterningen på panden og kog skyen løs.
            Jævn sovsen med 2 spsk mel rørt ud i lidt koldt vand, tilsæt fløde og kulør, og smag til.
            Server frikadellerne med kartofler, sovs og gerne syltede rødbeder.
            """
        ),
        o(
            "Spaghetti bolognese", 40,
            """
            500|g|hakket oksekød|K
            1|stk|løg|G
            2|fed|hvidløg|G
            2|stk|gulerødder|G
            2|dåse|hakkede tomater|O
            2|spsk|tomatpuré|O
            1|tsk|oregano|O
            400|g|spaghetti|O
            50|g|revet parmesan|M
            1|spsk|olie|S
            1|tsk|salt|S
            """,
            """
            Hak løg og hvidløg, og riv gulerødderne.
            Brun kødet i olie i en gryde. Tilsæt løg, hvidløg og gulerødder, og steg et par minutter.
            Tilsæt tomater, tomatpuré og oregano. Lad sovsen simre under låg i 20 minutter, og smag til med salt og peber.
            Kog spaghetti efter anvisningen på pakken.
            Server med revet parmesan.
            """
        ),
        o(
            "Lasagne", 90,
            """
            500|g|hakket oksekød|K
            1|stk|løg|G
            2|fed|hvidløg|G
            2|stk|gulerødder|G
            2|dåse|hakkede tomater|O
            2|spsk|tomatpuré|O
            12|stk|lasagneplader|O
            50|g|smør|M
            4|spsk|hvedemel|O
            7|dl|mælk|M
            150|g|revet ost|M
            1|tsk|salt|S
            """,
            """
            Lav kødsovs: brun kødet, tilsæt hakket løg, hvidløg, revne gulerødder, tomater og tomatpuré. Lad det simre i 20 minutter.
            Lav hvid sovs: smelt smørret, rør mel i, og spæd op med mælk under omrøring. Kog i 5 minutter og smag til med salt og muskat.
            Læg skiftevis kødsovs, lasagneplader og hvid sovs i et ovnfast fad. Slut med hvid sovs.
            Drys revet ost over.
            Bag i ovnen ved 200 °C i ca. 40 minutter, til lasagnen er gylden.
            """
        ),
        o(
            "Boller i karry", 60,
            """
            500|g|hakket svinekød|K
            1|stk|løg|G
            1|stk|æg|M
            3|spsk|hvedemel|O
            1|dl|mælk|M
            1|stk|porre|G
            2|spsk|karry|O
            40|g|smør|M
            1|dl|madlavningsfløde|M
            300|g|ris|O
            1|stk|bouillonterning|O
            1|tsk|salt|S
            """,
            """
            Rør farsen af kød, revet løg, æg, mel, mælk og salt.
            Bring 1 liter vand og bouillon i kog. Form små boller med en teske, og kog dem ca. 8 minutter. Gem kogevandet.
            Kog risene efter anvisningen.
            Smelt smørret, svits karry og den snittede porre, og rør 4 spsk mel i.
            Spæd op med ca. 7 dl af kogevandet, og kog sovsen igennem. Tilsæt fløde og bollerne.
            Server med ris.
            """
        ),
        o(
            "Kylling i karry", 40,
            """
            600|g|kyllingebryst|K
            1|stk|løg|G
            2|stk|æbler|G
            2|spsk|karry|O
            1|spsk|hvedemel|O
            2,5|dl|kokosmælk|O
            1|dl|madlavningsfløde|M
            1|stk|bouillonterning|O
            300|g|ris|O
            1|spsk|olie|S
            """,
            """
            Skær kyllingen i tern, og hak løg og æbler.
            Brun kyllingen i olie. Tilsæt løg og karry, og steg et par minutter.
            Drys mel over, og tilsæt kokosmælk, fløde, 2 dl vand og bouillonterning.
            Tilsæt æblerne, og lad retten simre i 15 minutter.
            Kog risene, og server.
            """
        ),
        o(
            "Stegt flæsk med persillesovs", 50,
            """
            800|g|skiveskåret flæsk|K
            1,2|kg|kartofler|G
            40|g|smør|M
            3|spsk|hvedemel|O
            6|dl|mælk|M
            1|bundt|persille|G
            1|tsk|salt|S
            """,
            """
            Kog kartoflerne.
            Læg flæsket på en bageplade med rist og bag det ved 220 °C i 25-30 minutter, til det er sprødt. Vend det undervejs.
            Smelt smørret, rør mel i, og spæd op med mælk. Kog sovsen i 5 minutter.
            Hak persillen fint, og rør den i sovsen. Smag til med salt.
            Server flæsket med kartofler og persillesovs.
            """
        ),
        o(
            "Hakkebøf med bløde løg", 40,
            """
            600|g|hakket oksekød|K
            3|stk|løg|G
            30|g|smør|M
            1|kg|kartofler|G
            1|stk|bouillonterning|O
            1|dl|madlavningsfløde|M
            1|spsk|hvedemel|O
            1|tsk|salt|S
            0,5|tsk|peber|S
            """,
            """
            Kog kartoflerne.
            Form kødet til 4 bøffer, og krydr dem med salt og peber.
            Snit løgene, og steg dem bløde og gyldne i smør. Tag dem af panden.
            Steg bøfferne 3-4 minutter på hver side.
            Kog panden af med 3 dl vand og bouillon, jævn med mel og tilsæt fløde.
            Server bøfferne med løg, sovs og kartofler.
            """
        ),
        o(
            "Tarteletter med høns i asparges", 50,
            """
            1|stk|grillkylling|K
            1|dåse|asparges|O
            40|g|smør|M
            4|spsk|hvedemel|O
            3|dl|mælk|M
            1|dl|madlavningsfløde|M
            1|stk|hønsebouillonterning|O
            12|stk|tarteletter|B
            1|tsk|salt|S
            """,
            """
            Pil kødet af kyllingen, og skær det i mindre stykker.
            Smelt smørret, rør mel i, og spæd op med mælk, fløde og asparges-lagen. Tilsæt bouillonterning.
            Kog sovsen i 5 minutter, og smag til.
            Tilsæt kylling og asparges, og varm det igennem.
            Lun tartelet-skallerne i ovnen ved 180 °C i 5 minutter, og fyld dem.
            """
        ),
        o(
            "Fiskefrikadeller med remoulade", 40,
            """
            600|g|fiskefars|K
            1|kg|kartofler|G
            40|g|smør|M
            2|stk|citroner|G
            1|stk|remoulade|O
            1|stk|agurk|G
            1|stk|rugbrød|B
            """,
            """
            Kog kartoflerne.
            Form fiskefarsen til frikadeller med en ske.
            Steg dem i smør ca. 4 minutter på hver side.
            Server med kartofler, remoulade, citronbåde og agurkesalat. Rugbrød passer også godt til.
            """
        ),
        o(
            "Mørbradgryde", 45,
            """
            600|g|svinemørbrad|K
            250|g|champignon|G
            1|stk|løg|G
            1|stk|rød peberfrugt|G
            2,5|dl|madlavningsfløde|M
            2|spsk|tomatpuré|O
            1|tsk|paprika|O
            1|stk|bouillonterning|O
            300|g|ris|O
            1|spsk|olie|S
            """,
            """
            Skær mørbraden i skiver, og brun dem i olie. Tag kødet af.
            Steg champignon, løg og peberfrugt.
            Tilsæt fløde, tomatpuré, paprika, bouillon og 1 dl vand.
            Kom kødet tilbage, og lad gryden simre i 10 minutter.
            Server med ris.
            """
        ),
        o(
            "Tacos", 30,
            """
            500|g|hakket oksekød|K
            1|pose|taco-krydderi|O
            8|stk|tacoskaller eller tortillas|B
            1|stk|iceberg-salat|G
            3|stk|tomater|G
            1|stk|agurk|G
            1|dåse|majs|O
            150|g|revet ost|M
            2|dl|creme fraiche|M
            1|glas|salsa|O
            """,
            """
            Brun kødet, og tilsæt taco-krydderi og 1 dl vand. Lad det simre i 5 minutter.
            Snit salat, tomat og agurk, og hæld vandet fra majsene.
            Lun skallerne eller tortillas i ovnen.
            Sæt det hele på bordet, så alle kan fylde deres egne tacos.
            """
        ),
        o(
            "Kyllingewraps", 30,
            """
            500|g|kyllingebryst|K
            8|stk|tortillas|B
            1|stk|hjertesalat|G
            2|stk|tomater|G
            1|stk|agurk|G
            1|stk|rød peberfrugt|G
            2|dl|creme fraiche|M
            100|g|revet ost|M
            1|tsk|paprika|O
            1|spsk|olie|S
            """,
            """
            Skær kyllingen i strimler, krydr med paprika og salt, og steg den i olie, til den er gennemstegt.
            Snit grøntsagerne.
            Lun tortillas på en tør pande.
            Fyld dem med kylling, grønt, creme fraiche og ost, og rul dem sammen.
            """
        ),
        o(
            "Hjemmelavet pizza", 75,
            """
            25|g|gær|M
            3|dl|lunkent vand|S
            500|g|hvedemel|O
            2|spsk|olivenolie|S
            1|tsk|salt|S
            1|dåse|hakkede tomater|O
            1|tsk|oregano|O
            250|g|revet mozzarella|M
            150|g|skinke|K
            150|g|champignon|G
            """,
            """
            Opløs gæren i det lunkne vand, og tilsæt olie, salt og mel. Ælt dejen smidig.
            Lad den hæve tildækket i 45 minutter.
            Kog tomaterne ind med oregano til en tyk sovs.
            Rul dejen ud på 2 bageplader. Fordel tomatsovs, ost og fyld.
            Bag i ovnen ved 250 °C i 10-12 minutter.
            """
        ),
        o(
            "Burgere", 40,
            """
            600|g|hakket oksekød|K
            4|stk|burgerboller|B
            1|stk|hjertesalat|G
            2|stk|tomater|G
            1|stk|rødløg|G
            4|skiver|cheddarost|M
            1|stk|dressing|O
            1|kg|ovnkartofler|F
            1|tsk|salt|S
            """,
            """
            Bag ovnkartoflerne efter anvisningen.
            Form kødet til 4 bøffer, krydr med salt og peber, og steg dem 3-4 minutter på hver side. Læg ost på til sidst.
            Rist burgerbollerne let.
            Byg burgerne med salat, tomat, rødløg, bøf og dressing.
            """
        ),
        o(
            "Chili con carne", 50,
            """
            500|g|hakket oksekød|K
            1|stk|løg|G
            2|fed|hvidløg|G
            1|stk|rød peberfrugt|G
            2|dåse|hakkede tomater|O
            1|dåse|kidneybønner|O
            1|tsk|spidskommen|O
            1|tsk|chilipulver|O
            300|g|ris|O
            2|dl|creme fraiche|M
            1|spsk|olie|S
            """,
            """
            Brun kødet i olie med hakket løg, hvidløg og peberfrugt.
            Tilsæt krydderier, tomater og de skyllede bønner.
            Lad retten simre i 25 minutter, og smag til med salt.
            Kog risene.
            Server med ris og creme fraiche.
            """
        ),
        o(
            "Kylling i fad med rodfrugter", 70,
            """
            1|stk|hel kylling (ca. 1,4 kg)|K
            1|kg|kartofler|G
            4|stk|gulerødder|G
            2|stk|pastinakker|G
            2|stk|rødløg|G
            3|spsk|olie|S
            1|tsk|timian|O
            1|tsk|salt|S
            """,
            """
            Skær kyllingen i 8 stykker.
            Skær kartofler og rodfrugter i både, og løgene i kvarte.
            Vend grøntsagerne med olie, timian, salt og peber, og læg dem i et stort fad med kyllingen ovenpå.
            Steg i ovnen ved 200 °C i ca. 50 minutter, til kyllingen er gennemstegt.
            """
        ),
        o(
            "Pasta carbonara", 25,
            """
            400|g|spaghetti|O
            200|g|bacon i tern|K
            3|stk|æg|M
            75|g|revet parmesan|M
            0,5|tsk|peber|S
            """,
            """
            Kog pastaen. Gem 1 dl af kogevandet.
            Steg baconen sprød.
            Pisk æg og parmesan sammen.
            Vend den varme pasta med bacon og æggeblandingen væk fra varmen. Tilsæt lidt kogevand, så sovsen bliver cremet.
            Krydr med peber og server.
            """
        ),
        o(
            "Laks i ovn med kartofler", 40,
            """
            600|g|laksefilet|K
            1|kg|små kartofler|G
            1|stk|citron|G
            1|bundt|dild|G
            2|dl|creme fraiche|M
            1|stk|broccoli|G
            1|spsk|olie|S
            1|tsk|salt|S
            """,
            """
            Kog kartoflerne.
            Læg laksen i et fad, krydr med salt, peber og citronskal.
            Bag den i ovnen ved 200 °C i 15-18 minutter.
            Kog broccolien i 3 minutter.
            Rør creme fraiche med hakket dild og citronsaft, og server det til.
            """
        ),
        o(
            "Stegt rødspætte med persillekartofler", 35,
            """
            8|stk|rødspættefileter|K
            1|dl|rugmel|O
            60|g|smør|M
            1|kg|kartofler|G
            1|bundt|persille|G
            2|stk|citroner|G
            1|tsk|salt|S
            """,
            """
            Kog kartoflerne.
            Vend fileterne i rugmel med salt og peber.
            Steg dem i smør 2-3 minutter på hver side.
            Vend de kogte kartofler med smør og hakket persille.
            Server med citronbåde og eventuelt remoulade.
            """
        ),
        o(
            "Gullasch", 120,
            """
            800|g|oksekød i tern|K
            2|stk|løg|G
            2|stk|rød peberfrugt|G
            2|spsk|paprika|O
            2|spsk|tomatpuré|O
            1|dåse|hakkede tomater|O
            1|stk|bouillonterning|O
            1|kg|kartofler|G
            1|spsk|olie|S
            """,
            """
            Brun kødet i olie i flere omgange.
            Tilsæt hakket løg, peberfrugt, paprika og tomatpuré.
            Tilsæt tomater, bouillon og 4 dl vand.
            Lad gryden simre under låg i ca. 1,5 time, til kødet er mørt.
            Server med kogte kartofler eller kartoffelmos.
            """
        ),
        o(
            "Millionbøf med kartoffelmos", 40,
            """
            500|g|hakket oksekød|K
            1|stk|løg|G
            2|spsk|hvedemel|O
            1|stk|bouillonterning|O
            1|tsk|kulør|O
            1,2|kg|kartofler (melede)|G
            2|dl|mælk|M
            40|g|smør|M
            1|tsk|salt|S
            """,
            """
            Kog kartoflerne møre, hæld vandet fra, og mos dem med varm mælk og smør. Smag til med salt.
            Brun kødet og det hakkede løg.
            Drys mel over, og tilsæt 5 dl vand, bouillon og kulør.
            Lad det simre i 15 minutter, og smag til.
            Server med kartoffelmos.
            """
        ),
        o(
            "Medister med stuvet hvidkål", 60,
            """
            800|g|medisterpølse|K
            1|stk|hvidkål (ca. 1 kg)|G
            40|g|smør|M
            3|spsk|hvedemel|O
            6|dl|mælk|M
            1|kg|kartofler|G
            0,25|tsk|muskatnød|O
            1|tsk|salt|S
            """,
            """
            Kog kartoflerne.
            Skær kålen i tern, og kog den i 10 minutter. Lad den dryppe af.
            Lav en hvid sovs af smør, mel og mælk, og vend kålen i. Smag til med salt og muskat.
            Steg medisteren på panden ved middel varme i ca. 15 minutter. Vend den jævnligt.
            Server med kartofler og stuvet kål.
            """
        ),
        o(
            "Biksemad", 40,
            """
            1|kg|kogte kartofler|G
            400|g|kogt kød eller pålægsrester|K
            2|stk|løg|G
            40|g|smør|M
            4|stk|æg|M
            1|glas|rødbeder|O
            1|stk|Worcestershire-sauce|O
            1|tsk|salt|S
            """,
            """
            Skær kartofler, kød og løg i små tern.
            Steg løgene bløde i smør, og tilsæt kartoflerne. Steg til de er gyldne.
            Tilsæt kødet, og varm det igennem. Smag til med salt og peber.
            Steg spejlæg.
            Server med spejlæg, rødbeder og Worcestershire-sauce.
            """
        ),
        o(
            "Brændende kærlighed", 40,
            """
            1,2|kg|kartofler (melede)|G
            2|dl|mælk|M
            40|g|smør|M
            250|g|bacon i tern|K
            2|stk|løg|G
            1|glas|rødbeder|O
            1|tsk|salt|S
            """,
            """
            Kog kartoflerne og mos dem med varm mælk og smør. Smag til med salt.
            Steg bacon sprød, og tilsæt løg i tynde skiver. Steg til løgene er bløde.
            Lav en fordybning i mosen, og fyld den med bacon og løg.
            Server med rødbeder.
            """
        ),
        o(
            "Kyllingerisotto", 45,
            """
            400|g|kyllingebryst|K
            300|g|risottoris|O
            1|stk|løg|G
            2|stk|hønsebouillonterninger|O
            150|g|ærter|F
            75|g|revet parmesan|M
            30|g|smør|M
            1|spsk|olie|S
            """,
            """
            Skær kyllingen i tern, og steg den i olie. Tag den af.
            Svits hakket løg og risene i smør.
            Tilsæt 1 liter varm bouillon lidt ad gangen under omrøring. Det tager ca. 20 minutter.
            Vend kylling, ærter og parmesan i, og smag til.
            """
        ),
        o(
            "Kyllingesuppe med boller", 70,
            """
            1|stk|hel kylling|K
            3|stk|gulerødder|G
            1|stk|porre|G
            1|stk|knoldselleri (lille)|G
            2|stk|hønsebouillonterninger|O
            250|g|hakket svinekød|K
            1|stk|æg|M
            2|spsk|hvedemel|O
            1|tsk|salt|S
            """,
            """
            Kog kyllingen i 2 liter vand med bouillon i ca. 50 minutter. Tag den op, og pil kødet af.
            Rør melboller eller kødboller af kød, æg, mel og salt.
            Skær grøntsagerne i tern og skiver, og kog dem i suppen i 10 minutter.
            Kog bollerne i suppen i 8 minutter.
            Kom kyllingekødet tilbage, og smag til.
            """
        ),
        o(
            "Butter chicken", 45,
            """
            600|g|kyllingelårfilet|K
            2|dl|yoghurt naturel|M
            2|spsk|garam masala|O
            1|stk|løg|G
            3|fed|hvidløg|G
            1|stk|frisk ingefær (lille)|G
            1|dåse|hakkede tomater|O
            50|g|smør|M
            1|dl|piskefløde|M
            300|g|basmatiris|O
            4|stk|naanbrød|B
            """,
            """
            Skær kyllingen i stykker, og vend den med yoghurt og 1 spsk garam masala. Lad den trække i 15 minutter.
            Steg kyllingen gylden i lidt smør, og tag den af.
            Svits løg, hvidløg og ingefær i resten af smørret. Tilsæt resten af krydderiet og tomaterne.
            Lad sovsen koge i 10 minutter, og blend den eventuelt glat.
            Tilsæt fløde og kylling, og lad det simre i 10 minutter.
            Server med ris og naanbrød.
            """
        ),
        o(
            "Wok med nudler og kylling", 30,
            """
            500|g|kyllingebryst|K
            250|g|ægnudler|O
            1|stk|broccoli|G
            2|stk|gulerødder|G
            1|stk|rød peberfrugt|G
            150|g|sukkerærter|G
            4|spsk|soyasauce|O
            2|spsk|sød chilisauce|O
            1|stk|frisk ingefær (lille)|G
            2|spsk|olie|S
            """,
            """
            Kog nudlerne efter anvisningen.
            Skær kyllingen i strimler, og steg den i olie på en varm wok eller pande.
            Tilsæt grøntsagerne og revet ingefær, og steg dem i 3-4 minutter.
            Tilsæt nudler, soya og chilisauce, og vend det hele godt sammen.
            """
        ),
        o(
            "Forloren hare", 80,
            """
            500|g|hakket svine- og kalvekød|K
            1|stk|løg|G
            1|stk|æg|M
            3|spsk|rasp|O
            1|dl|mælk|M
            100|g|bacon i skiver|K
            1|kg|kartofler|G
            2|dl|madlavningsfløde|M
            1|stk|bouillonterning|O
            1|spsk|ribsgelé|O
            1|tsk|salt|S
            """,
            """
            Rør farsen af kød, revet løg, æg, rasp, mælk, salt og peber.
            Form den til et aflangt brød i et ovnfast fad, og dæk det med bacon.
            Steg i ovnen ved 200 °C i ca. 50 minutter.
            Kog kartoflerne.
            Hæld skyen fra fadet i en gryde, tilsæt fløde, bouillon og ribsgelé, og jævn sovsen.
            Server i skiver med kartofler, sovs, ribsgelé og agurkesalat.
            """
        ),
        o(
            "Æggekage med flæsk", 30,
            """
            8|stk|æg|M
            2|dl|mælk|M
            2|spsk|hvedemel|O
            400|g|skiveskåret flæsk eller bacon|K
            3|stk|tomater|G
            1|bundt|purløg|G
            1|stk|rugbrød|B
            1|tsk|salt|S
            """,
            """
            Steg flæsket sprødt på en pande, og hæld det meste af fedtet fra.
            Pisk æg, mel, mælk og salt sammen.
            Hæld æggemassen på panden ved svag varme, og lad den stivne under låg i ca. 10 minutter.
            Fordel flæsk, tomatbåde og purløg på toppen.
            Server direkte fra panden med rugbrød.
            """
        ),
        o(
            "Kartoffel-porresuppe", 40,
            """
            1|kg|kartofler|G
            3|stk|porrer|G
            1|stk|løg|G
            1,2|l|vand|S
            2|stk|bouillonterninger|O
            1|dl|madlavningsfløde|M
            150|g|bacon i tern|K
            1|stk|flutes|B
            1|spsk|olie|S
            """,
            """
            Skræl kartoflerne og skær dem i tern. Rens porrerne og skær dem i skiver.
            Svits løg og porrer i olie, tilsæt kartofler, vand og bouillon.
            Kog suppen i 20 minutter, til kartoflerne er møre, og blend den eventuelt.
            Rør fløden i, og smag til med salt og peber.
            Steg baconen sprød, og drys den over suppen. Server med lun flute.
            """
        ),
        o(
            "Tomatsuppe med kødboller", 45,
            """
            2|dåse|hakkede tomater|O
            1|stk|løg|G
            2|fed|hvidløg|G
            1|stk|bouillonterning|O
            8|dl|vand|S
            1|dl|madlavningsfløde|M
            400|g|hakket svinekød|K
            1|stk|æg|M
            2|spsk|rasp|O
            150|g|makaroni|O
            """,
            """
            Svits hakket løg og hvidløg, tilsæt tomater, vand og bouillon, og kog i 15 minutter. Blend suppen glat.
            Rør kød, æg, rasp, salt og peber sammen, og form små kødboller.
            Kog kødbollerne og makaronien i suppen i ca. 10 minutter.
            Tilsæt fløden og smag til.
            """
        ),
        o(
            "Hamburgerryg med flødekartofler", 60,
            """
            800|g|hamburgerryg|K
            1,2|kg|kartofler|G
            3|dl|piskefløde|M
            2|dl|mælk|M
            2|fed|hvidløg|G
            100|g|revet ost|M
            1|stk|broccoli|G
            1|tsk|salt|S
            """,
            """
            Skær kartoflerne i tynde skiver og læg dem i et ovnfast fad.
            Varm fløde, mælk, presset hvidløg og salt, og hæld det over kartoflerne. Drys ost over.
            Bag flødekartoflerne ved 200 °C i ca. 45 minutter.
            Læg hamburgerryggen i ovnen de sidste 25 minutter.
            Kog broccolien, skær ryggen i skiver og server.
            """
        ),
        o(
            "Skipperlabskovs", 60,
            """
            600|g|oksekød i tern|K
            1,2|kg|kartofler|G
            2|stk|løg|G
            2|stk|laurbærblade|O
            1|stk|bouillonterning|O
            30|g|smør|M
            1|bundt|purløg|G
            1|glas|rødbeder|O
            1|stk|rugbrød|B
            """,
            """
            Brun kødet i smør i en gryde, og tilsæt løg i skiver.
            Tilsæt vand, så det dækker, samt bouillon og laurbærblade, og lad det simre i 30 minutter.
            Tilsæt kartofler i tern, og kog videre i 20 minutter, til kartoflerne begynder at falde ud.
            Rør godt, så labskovsen bliver tyk, og smag til med salt og peber.
            Server med smørklat, purløg, rødbeder og rugbrød.
            """
        ),
        o(
            "Svensk pølseret", 35,
            """
            600|g|wienerpølser|K
            1|stk|løg|G
            2,5|dl|madlavningsfløde|M
            1|dåse|hakkede tomater|O
            2|spsk|tomatpuré|O
            1|tsk|paprika|O
            300|g|ris|O
            1|spsk|olie|S
            """,
            """
            Skær pølserne i skiver og hak løget.
            Steg løg og pølser i olie et par minutter.
            Tilsæt tomater, tomatpuré, paprika og fløde, og lad retten simre i 10 minutter.
            Kog risene og server.
            """
        ),
        o(
            "Hjemmelavede hotdogs", 25,
            """
            8|stk|hotdogpølser|K
            8|stk|hotdogbrød|B
            1|stk|ketchup|O
            1|stk|sennep|O
            1|stk|remoulade|O
            1|pose|ristede løg|O
            1|glas|syltede agurker|O
            1|stk|rødløg|G
            """,
            """
            Varm pølserne i vand, der lige akkurat ikke koger, i 5 minutter.
            Lun brødene i ovnen.
            Hak rødløget fint.
            Sæt det hele på bordet, så alle kan bygge deres egen hotdog.
            """
        ),
        o(
            "Kyllingenuggets med kartoffelbåde", 45,
            """
            500|g|kyllingebryst|K
            1|stk|æg|M
            1|dl|hvedemel|O
            2|dl|rasp|O
            1|kg|kartofler|G
            3|spsk|olie|S
            1|stk|agurk|G
            1|dl|creme fraiche|M
            1|tsk|paprika|O
            1|tsk|salt|S
            """,
            """
            Skær kartoflerne i både, vend dem i olie, salt og paprika, og bag dem ved 220 °C i 35 minutter.
            Skær kyllingen i mundrette stykker.
            Vend stykkerne i mel, derefter i sammenpisket æg og til sidst i rasp.
            Læg dem på en bageplade, og bag dem i 15 minutter sammen med kartoflerne.
            Server med agurkestave og en dip af creme fraiche.
            """
        ),
        o(
            "Torsk i fad med grøntsager", 40,
            """
            600|g|torskefilet|K
            2|stk|porrer|G
            2|stk|gulerødder|G
            1|stk|squash|G
            2|dl|madlavningsfløde|M
            1|stk|citron|G
            1|kg|kartofler|G
            1|tsk|salt|S
            """,
            """
            Kog kartoflerne.
            Snit porrer, gulerødder og squash, og læg grøntsagerne i et ovnfast fad.
            Læg torsken ovenpå, krydr med salt, peber og revet citronskal, og hæld fløden over.
            Bag i ovnen ved 200 °C i 20 minutter.
            Server med kartofler og citronbåde.
            """
        ),
        o(
            "Pasta med kylling og pesto", 25,
            """
            400|g|pasta|O
            500|g|kyllingebryst|K
            1|glas|grøn pesto|O
            250|g|cherrytomater|G
            1|pose|babyspinat|G
            50|g|revet parmesan|M
            1|spsk|olie|S
            """,
            """
            Kog pastaen.
            Skær kyllingen i strimler, og steg den gennem i olie.
            Halver tomaterne.
            Vend pasta, kylling, pesto, tomater og spinat sammen.
            Drys parmesan over og server.
            """
        ),
        o(
            "Pasta med laks og spinat", 25,
            """
            400|g|pasta|O
            400|g|laksefilet|K
            2,5|dl|madlavningsfløde|M
            1|pose|babyspinat|G
            1|stk|citron|G
            2|fed|hvidløg|G
            1|spsk|olie|S
            """,
            """
            Kog pastaen.
            Skær laksen i tern, og steg den forsigtigt i olie med hvidløg.
            Hæld fløden på, og tilsæt revet citronskal og lidt citronsaft.
            Vend spinaten i, til den falder sammen, og smag til.
            Vend sovsen med pastaen.
            """
        ),
        o(
            "Makaroni med ost", 30,
            """
            400|g|makaroni|O
            40|g|smør|M
            3|spsk|hvedemel|O
            6|dl|mælk|M
            200|g|revet cheddar|M
            1|stk|broccoli|G
            150|g|skinke i tern|K
            """,
            """
            Kog makaronien.
            Smelt smørret, rør mel i, og spæd op med mælk. Kog sovsen i 5 minutter.
            Rør osten i, til den er smeltet.
            Vend makaroni, skinke og kogt broccoli i sovsen, hæld det i et fad, og gratinér ved 220 °C i 10 minutter.
            """
        ),
        o(
            "Shepherd's pie", 70,
            """
            500|g|hakket oksekød|K
            1|stk|løg|G
            2|stk|gulerødder|G
            150|g|ærter|F
            2|spsk|tomatpuré|O
            1|stk|bouillonterning|O
            1,2|kg|kartofler (melede)|G
            2|dl|mælk|M
            40|g|smør|M
            100|g|revet ost|M
            """,
            """
            Kog kartoflerne og mos dem med mælk og smør.
            Brun kødet med hakket løg og revne gulerødder.
            Tilsæt tomatpuré, bouillon og 2 dl vand, og lad det simre i 10 minutter. Vend ærterne i.
            Kom kødet i et fad, fordel kartoffelmosen ovenpå, og drys ost over.
            Bag ved 200 °C i 25 minutter, til toppen er gylden.
            """
        ),
        o(
            "Tærte med porrer og bacon", 70,
            """
            1|pakke|tærtedej|F
            3|stk|porrer|G
            200|g|bacon i tern|K
            4|stk|æg|M
            2|dl|mælk|M
            100|g|revet ost|M
            1|stk|salat|G
            1|tsk|salt|S
            """,
            """
            Rul tærtedejen ud i en tærteform, og forbag den ved 200 °C i 10 minutter.
            Steg bacon og porrer i skiver.
            Pisk æg, mælk, ost, salt og peber sammen.
            Fordel bacon og porrer i tærtebunden, og hæld æggemassen over.
            Bag ved 180 °C i 35 minutter. Server med salat.
            """
        ),
        o(
            "Pizzasnegle med salat", 60,
            """
            25|g|gær|M
            2,5|dl|lunkent vand|S
            450|g|hvedemel|O
            1|tsk|salt|S
            2|spsk|olie|S
            4|spsk|tomatpuré|O
            150|g|skinke|K
            200|g|revet ost|M
            1|stk|salat|G
            1|stk|agurk|G
            """,
            """
            Opløs gæren i vandet, tilsæt olie, salt og mel, og ælt en smidig dej. Lad den hæve i 30 minutter.
            Rul dejen ud til en stor firkant.
            Smør tomatpuré på, og fordel skinke og ost.
            Rul dejen sammen, skær den i skiver, og læg sneglene på en bageplade.
            Bag ved 220 °C i 12-15 minutter. Server med salat og agurk.
            """
        ),
        o(
            "Kylling i rød karry", 35,
            """
            600|g|kyllingebryst|K
            2|spsk|rød karrypasta|O
            4|dl|kokosmælk|O
            1|stk|rød peberfrugt|G
            150|g|bønner|G
            1|stk|lime|G
            300|g|jasminris|O
            1|bundt|koriander|G
            1|spsk|olie|S
            """,
            """
            Kog risene.
            Svits karrypastaen i olie, og tilsæt kyllingen i strimler.
            Hæld kokosmælken på, og lad det simre i 10 minutter.
            Tilsæt peberfrugt og bønner, og kog i 5 minutter.
            Smag til med limesaft, og drys koriander over.
            """
        ),
        o(
            "Nachos i fad", 30,
            """
            400|g|hakket oksekød|K
            1|pose|taco-krydderi|O
            1|pose|tortillachips|O
            1|dåse|kidneybønner|O
            1|dåse|majs|O
            200|g|revet ost|M
            2|dl|creme fraiche|M
            1|stk|avocado|G
            2|stk|tomater|G
            1|glas|salsa|O
            """,
            """
            Brun kødet, og tilsæt taco-krydderi, bønner og lidt vand.
            Fordel chips i et stort fad, og læg kød, majs og ost ovenpå.
            Bag ved 200 °C i 8-10 minutter, til osten er smeltet.
            Top med tomat, avocado, creme fraiche og salsa.
            """
        ),
        o(
            "Grøntsagslasagne", 80,
            """
            1|stk|squash|G
            1|stk|aubergine|G
            1|stk|rød peberfrugt|G
            1|stk|løg|G
            2|dåse|hakkede tomater|O
            12|stk|lasagneplader|O
            50|g|smør|M
            4|spsk|hvedemel|O
            7|dl|mælk|M
            150|g|revet mozzarella|M
            """,
            """
            Skær grøntsagerne i tern, og steg dem på en pande. Tilsæt tomaterne, og lad sovsen simre i 15 minutter.
            Lav en hvid sovs af smør, mel og mælk.
            Læg skiftevis grøntsagssovs, plader og hvid sovs i et fad.
            Drys ost over, og bag ved 200 °C i 40 minutter.
            """
        ),
        o(
            "Gulerodssuppe med ingefær", 35,
            """
            1|kg|gulerødder|G
            1|stk|løg|G
            1|stk|frisk ingefær (lille)|G
            2|stk|bouillonterninger|O
            1|l|vand|S
            2,5|dl|kokosmælk|O
            1|stk|flutes|B
            1|spsk|olie|S
            """,
            """
            Svits løg og revet ingefær i olie.
            Tilsæt gulerødder i skiver, vand og bouillon, og kog i 20 minutter.
            Blend suppen glat, og rør kokosmælken i.
            Smag til med salt og peber, og server med brød.
            """
        ),
        o(
            "Risengrød", 60,
            """
            3|dl|grødris|O
            1,5|l|sødmælk|M
            1|dl|vand|S
            0,5|tsk|salt|S
            50|g|smør|M
            2|spsk|kanelsukker|O
            """,
            """
            Kog vandet op, tilsæt risene, og kog i 2 minutter.
            Tilsæt mælken, og bring det i kog under omrøring.
            Lad grøden simre under låg ved svag varme i 45 minutter. Rør jævnligt, så den ikke brænder på.
            Smag til med salt, og server med en smørklat og kanelsukker.
            """
        ),
        o(
            "Æbleflæsk", 40,
            """
            800|g|skiveskåret flæsk|K
            1|kg|æbler (syrlige)|G
            2|stk|løg|G
            2|spsk|sukker|O
            1|stk|rugbrød|B
            """,
            """
            Steg flæsket sprødt på en pande eller i ovnen, og hæld det meste af fedtet fra.
            Skær æbler og løg i både, og steg dem bløde i lidt af flæskefedtet.
            Drys sukker over æblerne, og lad dem karamellisere let.
            Server flæsk og æbler med rugbrød.
            """
        ),
        o(
            "Skinke i fad", 50,
            """
            500|g|skinke i tern|K
            1|stk|løg|G
            250|g|champignon|G
            2,5|dl|madlavningsfløde|M
            2|spsk|tomatpuré|O
            1|tsk|paprika|O
            100|g|revet ost|M
            300|g|ris|O
            """,
            """
            Kog risene.
            Steg løg og champignon, og tilsæt skinken.
            Rør fløde, tomatpuré og paprika i, og hæld det i et ovnfast fad.
            Drys ost over, og bag ved 200 °C i 20 minutter. Server med ris.
            """
        ),
        o(
            "Wienerschnitzel", 40,
            """
            4|stk|kalveschnitzler|K
            1|stk|æg|M
            1|dl|rasp|O
            60|g|smør|M
            1|kg|kartofler|G
            300|g|ærter|F
            1|stk|citron|G
            1|glas|kapers|O
            1|tsk|salt|S
            """,
            """
            Kog kartoflerne og ærterne.
            Bank schnitzlerne tynde, krydr dem, og vend dem i sammenpisket æg og rasp.
            Steg dem i smør 2-3 minutter på hver side.
            Server med kartofler, ærter, brunet smør, citron og kapers.
            """
        ),
        o(
            "Pitabrød med kylling og tzatziki", 30,
            """
            500|g|kyllingebryst|K
            8|stk|pitabrød|B
            2|dl|græsk yoghurt|M
            1|stk|agurk|G
            2|fed|hvidløg|G
            1|stk|hjertesalat|G
            3|stk|tomater|G
            1|tsk|spidskommen|O
            1|spsk|olie|S
            """,
            """
            Skær kyllingen i strimler, krydr med spidskommen og salt, og steg den i olie.
            Riv halvdelen af agurken, pres vandet fra, og rør den med yoghurt og hvidløg til tzatziki.
            Snit salat, tomat og resten af agurken.
            Lun pitabrødene, og fyld dem med kylling, grønt og tzatziki.
            """
        ),
        o(
            "Kødboller i tomatsauce med spaghetti", 45,
            """
            500|g|hakket oksekød|K
            1|stk|æg|M
            3|spsk|rasp|O
            50|g|revet parmesan|M
            2|dåse|hakkede tomater|O
            1|stk|løg|G
            2|fed|hvidløg|G
            400|g|spaghetti|O
            1|spsk|olie|S
            """,
            """
            Rør kød, æg, rasp, halvdelen af parmesanen, salt og peber sammen, og form kødboller.
            Brun kødbollerne i olie, og tag dem af panden.
            Svits løg og hvidløg, tilsæt tomaterne, og læg kødbollerne tilbage. Lad det simre i 15 minutter.
            Kog spaghettien, og server med resten af parmesanen.
            """
        ),
        o(
            "Fiskeboller i hvid sovs", 30,
            """
            2|dåse|fiskeboller|O
            40|g|smør|M
            3|spsk|hvedemel|O
            1|stk|asparges (dåse)|O
            2|dl|mælk|M
            1|kg|kartofler|G
            1|bundt|persille|G
            """,
            """
            Kog kartoflerne.
            Hæld lagen fra fiskebollerne og aspargesene fra, og gem den.
            Smelt smørret, rør mel i, og spæd op med lage og mælk. Kog sovsen i 5 minutter.
            Tilsæt fiskeboller og asparges, og varm dem igennem. Drys persille over.
            """
        ),
        o(
            "Kyllingelår med ovnkartofler", 60,
            """
            8|stk|kyllingeunderlår|K
            1|kg|kartofler|G
            2|stk|rødløg|G
            3|spsk|olie|S
            1|tsk|paprika|O
            1|tsk|timian|O
            1|stk|agurk|G
            2|dl|creme fraiche|M
            1|tsk|salt|S
            """,
            """
            Skær kartofler og løg i både, og vend dem med olie, salt og timian.
            Gnid kyllingen med olie, paprika og salt.
            Læg det hele på en bageplade, og bag ved 210 °C i 45 minutter.
            Server med agurkesalat og creme fraiche.
            """
        ),
        o(
            "Vegetarisk chili sin carne", 45,
            """
            1|stk|løg|G
            2|fed|hvidløg|G
            1|stk|rød peberfrugt|G
            2|stk|gulerødder|G
            2|dåse|hakkede tomater|O
            1|dåse|kidneybønner|O
            1|dåse|sorte bønner|O
            1|tsk|spidskommen|O
            300|g|ris|O
            2|dl|creme fraiche|M
            1|spsk|olie|S
            """,
            """
            Hak løg og hvidløg, og skær peberfrugt og gulerødder i tern.
            Svits grøntsagerne i olie med spidskommen.
            Tilsæt tomater og de skyllede bønner, og lad det simre i 25 minutter.
            Kog risene, og server med creme fraiche.
            """
        ),
        o(
            "Tortillalasagne", 50,
            """
            500|g|hakket oksekød|K
            1|pose|taco-krydderi|O
            1|dåse|hakkede tomater|O
            1|dåse|majs|O
            8|stk|tortillas|B
            2|dl|creme fraiche|M
            200|g|revet ost|M
            1|stk|salat|G
            """,
            """
            Brun kødet, og tilsæt taco-krydderi, tomater og majs. Lad det simre i 10 minutter.
            Læg skiftevis tortillas, kødsovs, creme fraiche og ost i et ovnfast fad.
            Slut med ost.
            Bag ved 200 °C i 20 minutter. Server med salat.
            """
        ),
        o(
            "Kalvefrikassé", 100,
            """
            800|g|kalvekød i tern|K
            3|stk|gulerødder|G
            1|stk|porre|G
            1|stk|knoldselleri (lille)|G
            1|stk|bouillonterning|O
            40|g|smør|M
            3|spsk|hvedemel|O
            1|dl|madlavningsfløde|M
            1|kg|kartofler|G
            1|bundt|persille|G
            """,
            """
            Kog kødet i vand med bouillon i ca. 1 time, til det er mørt. Gem suppen.
            Tilsæt grøntsagerne i tern de sidste 15 minutter.
            Kog kartoflerne.
            Lav en sovs af smør, mel og 6 dl af suppen, og tilsæt fløde.
            Kom kød og grøntsager i sovsen, og drys persille over.
            """
        ),
        o(
            "Stegt ris med æg og grøntsager", 25,
            """
            300|g|ris (kogt dagen før)|O
            4|stk|æg|M
            300|g|frosne grøntsager (wokblanding)|F
            200|g|skinke i tern|K
            4|spsk|soyasauce|O
            3|stk|forårsløg|G
            2|spsk|olie|S
            """,
            """
            Brug kolde ris, gerne kogt dagen før.
            Steg grøntsager og skinke i olie på en varm pande eller wok.
            Skub det til siden, og rør æggene sammen på panden.
            Tilsæt risene og soyasaucen, og steg det hele, til det er varmt.
            Drys forårsløg over og server.
            """
        ),
    )
}
