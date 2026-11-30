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
    )
}
