# Familietavlen

Familieplanner til en Lenovo Tab P11 (2021), der hænger på væggen: liggende format, altid tændt og fuld skærm med kode.

Den færdige APK ligger under **Releases** (nyeste `build-N` → `Familietavlen.apk`). Hvert push til `main` bygger automatisk en ny.

## Funktioner
- **Forside**: ur, dato og uge samt kort for dagens kalender, aftensmad, skole (med "husk"), børnehave, pligter med stjerner og huskeliste, plus sticky notes. Der er et særskilt weekendlayout.
- **Kalender**: dags-, uge- og månedsvisning. Man kan oprette, redigere og slette aftaler og vælge personer. Tovejs-synkronisering med Google Kalender sker hvert 5. minut, mens tavlen er synlig, og hvert 15. minut i baggrunden. Ændringer gemmes i kø uden net.
- **Skoleskema**: mandag-fredag for hvert skolebarn med fag, tid og farve. Man kan tilføje en time til flere dage på én gang, og der er et "husk"-felt for hver dag.
- **Børnehave**: fast ugeskema og særlige dage, der erstatter den faste tekst.
- **Pligter**: pligter for hvert barn (hver dag, bestemte dage eller én gang) med 1-5 stjerner. Der er en ugeoversigt, og man kan give, fjerne og nulstille stjerner (PIN).
- **Madplan**: 7 dage. Retten vælges fra opskrifterne, som fritekst eller som "tilfældig ret", og antal personer kan sættes for hver dag. Ugens ingredienser overføres samlet til indkøbslisten (basisvarer kan vælges fra).
- **Opskrifter**: 30 danske livretter, der kan skaleres fra 1 til 10 personer, og man kan lave sine egne.
- **Indkøb**: faste varer-knapper, forslag mens man skriver og stemmeinput på dansk ("to liter mælk, æg og rugbrød"). Ens varer lægges sammen, listen grupperes efter butiksafdeling, og man kan se, hvem der har tilføjet hvad. Listen kan sendes via Gmail (PIN).
- **Noter**: sticky notes (vælg, om de vises på forsiden) og huskeliste.
- **Natdæmpning**: mellem de valgte tider dæmpes skærmen til minimum med et svagt ur og morgendagens første aftale. Et tryk vækker tavlen i 2 minutter.
- **Fuld skærm og kiosk**: appen fastgøres (skærmfastgørelse) og kan vælges som startskærm-app. Den genstarter efter crash og strømsvigt, og tilbage-knappen lukker den ikke. Efter 3 minutter uden brug vender den tilbage til forsiden.
- **Voksen-PIN**: kræves til indstillinger, sletning, pligter og stjerner, afsendelse af indkøbslisten og til at forlade fuld skærm. Ved "Glemt koden?" sendes en engangskode til Google-kontoen.
- **Backup**: hver nat kl. 03 til Google Drive (skjult app-mappe). De seneste 14 backups gemmes, og man kan gendanne en backup fra Indstillinger.

## 1. Fast signeringsnøgle (én gang)
Repositoriet indeholder en krypteret signeringsnøgle (`noegle/familie.jks.enc`). Adgangskoden er ikke i repositoriet. GitHub skal have den som en "secret":

1. Gå til github.com → **familietavle** → **Settings** → **Secrets and variables** → **Actions**.
2. Tryk på **New repository secret**.
3. Name: `FAMILIE_NOEGLE`. Secret: den adgangskode, du har fået af Claude.
4. Tryk på **Add secret**. Byg derefter igen (Actions → Byg APK → Run workflow), eller bed Claude om at bygge.

Uden denne secret bliver APK-filen signeret med en midlertidig nøgle, og så virker Google-login ikke.

Nøglens **SHA-1** (bruges i Google Cloud):
```
9C:9B:08:70:66:63:12:EF:F3:57:2D:56:DF:63:25:1E:DD:74:71:12
```

## 2. Google Cloud (til kalender, Gmail og backup)
Det tager ca. 10 minutter og gøres på en computer eller telefon på https://console.cloud.google.com

1. **Opret projekt**: Vælg projekt (øverst) → *Nyt projekt* → navn "Familietavlen" → *Opret*.
2. **Slå API'er til**: *API'er og tjenester* → *Bibliotek*. Søg og tryk **Aktivér** på:
   - Google Calendar API
   - Gmail API
   - Google Drive API
3. **OAuth-samtykkeskærm** (*Google Auth Platform* → *Branding* / *OAuth-samtykkeskærm*):
   - Appnavn: Familietavlen. Support-mail og udvikler-mail: din egen.
   - Målgruppe: **Ekstern**.
   - Under *Dataadgang* tilføjer du disse scopes:
     `https://www.googleapis.com/auth/calendar`,
     `https://www.googleapis.com/auth/gmail.send`,
     `https://www.googleapis.com/auth/drive.appdata`
   - Under *Målgruppe*: tryk **Udgiv app** (status "I produktion"). Ellers udløber login efter 7 dage. Appen skal ikke verificeres til privat brug.
4. **Opret Android-klient**: *Klienter* (eller *Loginoplysninger*) → *Opret klient* → Programtype **Android**:
   - Pakkenavn: `dk.familietavlen`
   - SHA-1-certifikatfingeraftryk: `9C:9B:08:70:66:63:12:EF:F3:57:2D:56:DF:63:25:1E:DD:74:71:12`
   - Tryk på *Opret*.
5. Vent 5-10 minutter (Google er lidt om at opdatere).

## 3. Log ind på tavlen
1. Familietavlen → **Indstillinger** (PIN) → **Google** → **Log ind med Google**.
2. Vælg kontoen. Google viser "Google har ikke verificeret denne app" → **Avanceret** → **Gå til Familietavlen** → giv adgang.
   Hvis login-vinduet ikke åbner, så tryk først **Forlad fuld skærm**, log ind, og start fuld skærm igen.
3. Vælg, hvilke kalendere der skal **vises**, og hvilke nye aftaler skal **skrives** til.
4. Tilføj **mailmodtagere** til indkøbslisten.

**Din kones kalender**: Hun åbner Google Kalender → Indstillinger → sin kalender → *Del med bestemte personer* → tilføjer kontoen fra tavlen med **"Foretag ændringer i begivenheder"**. Tryk derefter på **Hent kalendere igen** på tavlen, og sæt flueben ved Vis og Skriv. Alternativt opretter I en fælles "Familie"-kalender, som I begge abonnerer på.

## 4. Installér og opsæt tabletten
1. Hent `Familietavlen.apk` fra Releases på tabletten, og tryk på den. Tillad "Installér ukendte apps".
   *Kom du fra en build lavet før den faste nøgle: afinstallér den gamle version først.*
2. Gennemfør opstartsguiden (PIN og familie).
3. Android-indstillinger på tabletten:
   - **Skærmlås-PIN**: Indstillinger → Sikkerhed → Skærmlås → PIN.
   - **Fastgør app**: Indstillinger → Sikkerhed → Avanceret → *Fastgør app* → til, og slå *Bed om PIN før frigørelse* til.
   - **Batteribeskyttelse**: Indstillinger → Batteri → *Batteribeskyttelsestilstand* → til (stopper opladningen ved 60 %).
   - **Talegenkendelse uden net** (valgfrit): Google-appen → Indstillinger → Stemme → Offlinetalegenkendelse → hent dansk.
4. I Familietavlen → Indstillinger → **Fuld skærm**: vælg som startskærm-app, og undtag fra batterioptimering.

Efter en genstart eller et strømsvigt skal en voksen taste tablettens skærmlås-PIN én gang. Derefter starter tavlen af sig selv.

## Projektstruktur
```
app/src/main/java/dk/familietavlen/
  FamilieApp.kt, MainActivity.kt   app-start, fuld skærm, hold skærmen tændt
  data/                            Room-database, DAO'er, indstillinger, opskrifter, indkøbslogik
  google/                          login, Kalender-, Gmail- og Drive-API, synkronisering, baggrundsjob
  sikkerhed/                       PIN, PIN-tastatur, skærmfastgørelse
  ui/                              én mappe pr. fane + fælles komponenter og tema
```
