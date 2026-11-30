# Familietavlen – fase 1

Familieplanner til Lenovo Tab P11 (2021): liggende format, altid tændt og fuld skærm med kode.

## Hvad fase 1 indeholder
- Mørk tavle-tema med store skrifter og navigation i venstre side (10 faner)
- Opstartsguide: voksen-PIN (indtastes to gange) og oprettelse af familien
- Voksen-PIN: gemt som PBKDF2-hash, spærring i 1 minut efter 5 forkerte forsøg, låst op i 2 minutter ad gangen
- Fuld skærm: skjulte systembjælker, skærmfastgørelse (startLockTask), mulighed for at vælge appen som startskærm og en knap til "Forlad fuld skærm" (kræver PIN)
- Skærmen holdes tændt. Tilbage-knappen fører altid til forsiden, og tavlen vender selv tilbage til forsiden efter 3 minutter uden brug
- Forsiden: ur, dato og ugenummer, samt kort for kalender, aftensmad, skole, børnehave, pligter (med afkrydsning og stjerner) og huskeliste (med tilføjelse), plus sticky notes. Der er et særskilt weekendlayout, og dagen skifter automatisk ved midnat
- Database til hele appen (Room). Alle tabeller til de senere faser findes allerede
- Indstillinger (kræver PIN): familie, fuld skærm, startskærm, batterioptimering, hold skærm tændt, skift PIN, eksempeldata og fejllog

Fanerne Kalender, Skole, Børnehave, Pligter, Madplan, Opskrifter, Indkøb og Noter viser "Kommer i fase X".

## Byg APK-filen med GitHub (uden Android Studio)
1. Opret et **privat** repository på github.com, fx `familietavlen`.
2. Upload hele indholdet af denne mappe, inklusive den skjulte mappe `.github`. Det nemmeste er GitHub Desktop eller `git push`.
3. Gå til fanen **Actions** i repositoriet. Workflowet "Byg APK" starter af sig selv ved hvert push til `main`. Du kan også starte det manuelt med "Run workflow".
4. Når byggeriet er færdigt (ca. 5-8 min.), åbner du kørslen og henter **Familietavlen-apk** under *Artifacts*. Zip-filen indeholder:
   - `Familietavlen.apk` (release, den hurtigste)
   - `Familietavlen-debug.apk`

### Fast signeringsnøgle (anbefales nu, kræves i fase 4)
Google-login i fase 4 kræver, at APK-filen altid er signeret med den samme nøgle. Lav den én gang på en computer med Java:

```
keytool -genkeypair -v -keystore familie.jks -alias familie -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 familie.jks > familie.b64      (på Mac: base64 -i familie.jks -o familie.b64)
```

Under repositoriets **Settings → Secrets and variables → Actions** opretter du disse fire secrets:

| Navn | Værdi |
|---|---|
| `FAMILIE_KEYSTORE_BASE64` | indholdet af `familie.b64` |
| `FAMILIE_KEYSTORE_PASSWORD` | den adgangskode, du valgte |
| `FAMILIE_KEY_ALIAS` | `familie` |
| `FAMILIE_KEY_PASSWORD` | den adgangskode, du valgte |

Gem `familie.jks` og adgangskoden et sikkert sted. Hvis nøglen skiftes, skal appen afinstalleres og installeres igen.

## Installér på tabletten
1. Hent zip-filen fra Actions på tabletten (eller kopiér `Familietavlen.apk` over med USB), og pak den ud.
2. Tryk på `Familietavlen.apk`. Første gang skal du tillade "Installér ukendte apps" for den app, du åbner filen fra (fx Filer eller Chrome).
3. Åbn Familietavlen, og gennemfør opstartsguiden.

## Opsætning af tabletten (always-on)
- **Skærmlås-PIN**: Indstillinger → Sikkerhed → Skærmlås → PIN.
- **Fastgør app**: Indstillinger → Sikkerhed → Avanceret → *Fastgør app* → slå til, og slå også *Bed om PIN før frigørelse* til.
- **Startskærm-app**: I Familietavlen: Indstillinger → Fuld skærm → "Vælg", og vælg Familietavlen.
- **Batteribeskyttelse**: Indstillinger → Batteri → *Batteribeskyttelsestilstand* → slå til (opladningen stopper ved 60 %).
- **Batterioptimering**: I Familietavlen: Indstillinger → Fuld skærm → "Undtag".
- **Wifi**: Indstillinger → Netværk → Wifi → Præferencer → *Hold wifi tændt under dvale* → Altid (hvis menuen findes).

Bemærk: Efter en genstart eller et strømsvigt skal en voksen taste tablettens skærmlås-PIN én gang. Derefter starter tavlen af sig selv.

## Test af fase 1 – tjekliste
- [ ] Opstartsguiden: PIN tastes to gange, familien oprettes (mindst én voksen)
- [ ] Forsiden vises i fuld skærm uden status- og navigationsbjælker
- [ ] Indstillinger → Eksempeldata → "Indlæs eksempeldata" fylder forsiden
- [ ] Pligter og huskeliste kan krydses af direkte på forsiden. Stjernerne tælles op
- [ ] "+" på huskelisten tilføjer et punkt med den aktive profils emoji
- [ ] Profilvælgeren (avatar øverst til venstre) skifter, hvem der er aktiv
- [ ] Indstillinger kræver PIN. 5 forkerte forsøg giver 1 minuts spærring
- [ ] "Forlad fuld skærm" frigør appen. "Start fuld skærm" fastgør den igen
- [ ] Tilbage-knappen lukker ikke appen
- [ ] Efter 3 minutter uden berøring vender tavlen tilbage til forsiden
- [ ] Tjek, om kortene på forsiden kan læses fra den afstand, tavlen skal hænge i

## Projektstruktur
```
app/src/main/java/dk/familietavlen/
  FamilieApp.kt, MainActivity.kt      app-start, fuld skærm, hold skærmen tændt
  data/                               Room-database, DAO'er, indstillinger, eksempeldata
  sikkerhed/                          PIN, PIN-tastatur, skærmfastgørelse
  ui/FamilieAppRod.kt                 navigation og profilvælger
  ui/hjem/                            forsiden
  ui/indstillinger/                   indstillinger
  ui/opstart/                         opstartsguide
  ui/familie/                         profiler
  ui/komponenter/, ui/tema/           fælles komponenter og tema
```
