package app.amoenus.launcher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Sprache der Oberfläche. Die Texte stehen im Code auf Deutsch; `tr()` liefert die Übersetzung
 * der gewählten Sprache. Weil `lang` ein Compose-Zustand ist, schaltet die Oberfläche sofort um.
 */
object I18n {
    /** Code, Eigenname, englischer Name – Reihenfolge wie im Sprach-Menü. */
    val LANGUAGES = listOf(
        Triple("de", "Deutsch", "German"),
        Triple("en", "English", "English"),
        Triple("pl", "Polski", "Polish"),
        Triple("it", "Italiano", "Italian"),
        Triple("fr", "Français", "French"),
        Triple("es", "Español", "Spanish"),
    )
    private val ORDER = listOf("en", "pl", "it", "fr", "es")

    var lang by mutableStateOf("de"); private set
    val locale: Locale get() = Locale(lang)
    private var sp: android.content.SharedPreferences? = null

    fun init(context: Context) {
        sp = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)
        val system = Locale.getDefault().language
        lang = sp?.getString("language", null) ?: (if (LANGUAGES.any { it.first == system }) system else "de")
    }

    fun choose(code: String) {
        lang = code
        sp?.edit()?.putString("language", code)?.apply()
    }

    fun name(code: String = lang) = LANGUAGES.first { it.first == code }.second

    fun tr(de: String): String {
        if (lang == "de") return de
        val i = ORDER.indexOf(lang)
        return T[de]?.getOrNull(i) ?: de
    }

    private fun t(en: String, pl: String, it: String, fr: String, es: String) = arrayOf(en, pl, it, fr, es)

    private val T: Map<String, Array<String>> = mapOf(
        // Neu in 0.12
        "Deutscher Wetterdienst" to t("German Weather Service (DWD)", "Niemiecka Służba Meteorologiczna (DWD)", "Servizio meteorologico tedesco (DWD)", "Service météo allemand (DWD)", "Servicio Meteorológico Alemán (DWD)"),
        "Deutschland: Deutscher Wetterdienst · sonst Open-Meteo" to t("Germany: DWD · elsewhere Open-Meteo", "Niemcy: DWD · gdzie indziej Open-Meteo", "Germania: DWD · altrove Open-Meteo", "Allemagne : DWD · ailleurs Open-Meteo", "Alemania: DWD · en otros lugares Open-Meteo"),
        "Nur Deutschland · über Bright Sky" to t("Germany only · via Bright Sky", "Tylko Niemcy · przez Bright Sky", "Solo Germania · tramite Bright Sky", "Allemagne uniquement · via Bright Sky", "Solo Alemania · a través de Bright Sky"),
        "Weltweit · nutzt für Deutschland das DWD-Modell ICON" to t("Worldwide · uses the DWD ICON model for Germany", "Cały świat · dla Niemiec model DWD ICON", "In tutto il mondo · per la Germania il modello DWD ICON", "Monde entier · modèle DWD ICON pour l'Allemagne", "Todo el mundo · usa el modelo DWD ICON para Alemania"),
        "Windig" to t("Windy", "Wietrznie", "Ventoso", "Venteux", "Ventoso"),
        "Integrierte Apps" to t("Built-in apps", "Wbudowane aplikacje", "App integrate", "Applications intégrées", "Apps integradas"),
        "Apps-Design" to t("App design", "Wygląd aplikacji", "Design app", "Design des applications", "Diseño de apps"),
        "Monochrome Apps" to t("Monochrome apps", "Aplikacje monochromatyczne", "App monocromatiche", "Applications monochromes", "Aplicaciones monocromas"),
        "Originale App-Farben" to t("Original app colours", "Oryginalne kolory aplikacji", "Colori originali delle app", "Couleurs d'origine", "Colores originales"),
        "Weiße Kacheln, dunkles Logo · 80 % Deckkraft" to t("White tiles, dark logo · 80 % opacity", "Białe kafelki, ciemne logo · 80 % krycia", "Riquadri bianchi, logo scuro · 80 % opacità", "Tuiles blanches, logo sombre · 80 % d'opacité", "Mosaicos blancos, logo oscuro · 80 % opacidad"),
        "Vergrößerungsglas" to t("Magnifying glass", "Szkło powiększające", "Lente d'ingrandimento", "Loupe", "Lupa"),
        "App-Kacheln wölben sich beim Auswählen" to t("App tiles bulge when selected", "Kafelki uwypuklają się po wybraniu", "I riquadri si incurvano quando selezionati", "Les tuiles se bombent à la sélection", "Los mosaicos se abomban al seleccionarlos"),
        "Glasfenster" to t("Glass windows", "Szklane okna", "Finestre di vetro", "Fenêtres en verre", "Ventanas de cristal"),
        "Alle Fenster als dunkles Glas" to t("All windows as dark glass", "Wszystkie okna jako ciemne szkło", "Tutte le finestre in vetro scuro", "Toutes les fenêtres en verre sombre", "Todas las ventanas como cristal oscuro"),
        "Alle Fenster und Leiste als dunkles Glas" to t("All windows and the bar as dark glass", "Wszystkie okna i pasek jako ciemne szkło", "Tutte le finestre e la barra in vetro scuro", "Toutes les fenêtres et la barre en verre sombre", "Todas las ventanas y la barra como cristal oscuro"),
        "Kacheln in Menüs & Symbole der Statusleiste" to t("Menu tiles & status bar icons", "Kafelki menu i ikony paska stanu", "Riquadri dei menu e icone della barra di stato", "Tuiles des menus et icônes de la barre d'état", "Mosaicos de menús e iconos de la barra de estado"),
        "Alle Fenster" to t("All windows", "Wszystkie okna", "Tutte le finestre", "Toutes les fenêtres", "Todas las ventanas"),
        "Neu bei Plex" to t("New on Plex", "Nowe w Plex", "Novità su Plex", "Nouveau sur Plex", "Novedades en Plex"),
        "NEU BEI PLEX · FILM" to t("NEW ON PLEX · MOVIE", "NOWE W PLEX · FILM", "NOVITÀ SU PLEX · FILM", "NOUVEAU SUR PLEX · FILM", "NOVEDADES EN PLEX · PELÍCULA"),
        "NEU BEI PLEX · SERIE" to t("NEW ON PLEX · SHOW", "NOWE W PLEX · SERIAL", "NOVITÀ SU PLEX · SERIE", "NOUVEAU SUR PLEX · SÉRIE", "NOVEDADES EN PLEX · SERIE"),
        "WEITERSCHAUEN · FILM" to t("CONTINUE WATCHING · MOVIE", "OGLĄDAJ DALEJ · FILM", "CONTINUA A GUARDARE · FILM", "REPRENDRE · FILM", "SEGUIR VIENDO · PELÍCULA"),
        "WEITERSCHAUEN · FOLGE" to t("CONTINUE WATCHING · EPISODE", "OGLĄDAJ DALEJ · ODCINEK", "CONTINUA A GUARDARE · EPISODIO", "REPRENDRE · ÉPISODE", "SEGUIR VIENDO · EPISODIO"),
        "Weiterschauen" to t("Continue watching", "Oglądaj dalej", "Continua a guardare", "Reprendre", "Seguir viendo"),
        "OK: In Plex öffnen   ◀ ▶ blättern" to t("OK: open in Plex   ◀ ▶ browse", "OK: otwórz w Plex   ◀ ▶ przeglądaj", "OK: apri in Plex   ◀ ▶ scorri", "OK : ouvrir dans Plex   ◀ ▶ parcourir", "OK: abrir en Plex   ◀ ▶ pasar"),
        "Aktualisiere …" to t("Refreshing …", "Odświeżanie …", "Aggiornamento …", "Actualisation …", "Actualizando …"),
        "noch %s" to t("%s left", "jeszcze %s", "ancora %s", "encore %s", "quedan %s"),
        "FSK %s" to t("Ages %s", "Od %s lat", "Età %s", "Âge %s", "Edad %s"),
        "Plex verbinden" to t("Connect Plex", "Połącz Plex", "Collega Plex", "Connecter Plex", "Conectar Plex"),
        "Weiterschauen aus deiner Plex-Mediathek" to t("Continue watching from your Plex library", "Oglądaj dalej z biblioteki Plex", "Continua a guardare dalla tua libreria Plex", "Reprendre depuis ta médiathèque Plex", "Sigue viendo desde tu biblioteca de Plex"),
        "Plex-Token" to t("Plex token", "Token Plex", "Token Plex", "Jeton Plex", "Token de Plex"),
        "Plex-Token eingeben" to t("Enter Plex token", "Wpisz token Plex", "Inserisci il token Plex", "Saisir le jeton Plex", "Introduce el token de Plex"),
        "Der Token wird verschlüsselt auf diesem Gerät gespeichert und nicht weitergegeben." to t("The token is stored encrypted on this device and never shared.", "Token jest zaszyfrowany na tym urządzeniu i nie jest udostępniany.", "Il token è salvato crittografato su questo dispositivo e non viene condiviso.", "Le jeton est chiffré sur cet appareil et n'est jamais partagé.", "El token se guarda cifrado en este dispositivo y no se comparte."),
        "Server wird automatisch gefunden" to t("Server is found automatically", "Serwer zostanie znaleziony automatycznie", "Il server viene trovato automaticamente", "Le serveur est trouvé automatiquement", "El servidor se encuentra automáticamente"),
        "Über dein Plex-Konto: zu Hause direkt im Heimnetz, unterwegs (z. B. Ferienwohnung) über das Internet. Keine Adresse nötig." to t("Via your Plex account: at home on the local network, away over the internet. No address needed.", "Przez konto Plex: w domu w sieci lokalnej, poza domem przez internet. Adres nie jest potrzebny.", "Tramite il tuo account Plex: a casa nella rete locale, fuori tramite internet. Nessun indirizzo necessario.", "Via ton compte Plex : à la maison sur le réseau local, ailleurs par Internet. Aucune adresse nécessaire.", "A través de tu cuenta de Plex: en casa en la red local, fuera por internet. No hace falta dirección."),
        "Server-Adresse manuell (optional)" to t("Server address manually (optional)", "Adres serwera ręcznie (opcjonalnie)", "Indirizzo server manuale (facoltativo)", "Adresse du serveur manuelle (facultatif)", "Dirección del servidor manual (opcional)"),
        "Token finden" to t("Find token", "Znajdź token", "Trova token", "Trouver le jeton", "Encontrar token"),
        "So findest du deinen Plex-Token" to t("How to find your Plex token", "Jak znaleźć token Plex", "Come trovare il tuo token Plex", "Comment trouver ton jeton Plex", "Cómo encontrar tu token de Plex"),
        "Fragen Sie KI." to t("Ask an AI.", "Zapytaj AI.", "Chiedi a un'IA.", "Demandez à une IA.", "Pregunta a una IA."),
        "Schließen" to t("Close", "Zamknij", "Chiudi", "Fermer", "Cerrar"),
        "Abbrechen" to t("Cancel", "Anuluj", "Annulla", "Annuler", "Cancelar"),
        "Verbinden" to t("Connect", "Połącz", "Collega", "Connecter", "Conectar"),
        "Verbinde …" to t("Connecting …", "Łączenie …", "Connessione …", "Connexion …", "Conectando …"),
        "Plex-Server gerade nicht erreichbar – ist der Server-Rechner eingeschaltet?" to t("Plex server not reachable right now – is the server computer switched on?", "Serwer Plex jest teraz niedostępny – czy komputer z serwerem jest włączony?", "Server Plex non raggiungibile – il computer del server è acceso?", "Serveur Plex injoignable – l'ordinateur du serveur est-il allumé ?", "Servidor de Plex no disponible: ¿está encendido el equipo del servidor?"),
        "Plex: %s" to t("Plex: %s", "Plex: %s", "Plex: %s", "Plex : %s", "Plex: %s"),
        "Steuerkreuz: navigieren  •  OK: öffnen  •  OK 2 s halten: Menü  •  Zurück: schließen" to t("D-pad: navigate  •  OK: open  •  Hold OK 2 s: menu  •  Back: close", "Strzałki: nawigacja  •  OK: otwórz  •  Przytrzymaj OK 2 s: menu  •  Wstecz: zamknij", "Frecce: naviga  •  OK: apri  •  Tieni OK 2 s: menu  •  Indietro: chiudi", "Croix : naviguer  •  OK : ouvrir  •  Maintenir OK 2 s : menu  •  Retour : fermer", "Cruceta: navegar  •  OK: abrir  •  Mantener OK 2 s: menú  •  Atrás: cerrar"),
        // Einstellungen
        "Einstellungen" to t("Settings", "Ustawienia", "Impostazioni", "Paramètres", "Ajustes"),
        "Apps" to t("Apps", "Aplikacje", "App", "Applications", "Aplicaciones"),
        "Interface" to t("Interface", "Interfejs", "Interfaccia", "Interface", "Interfaz"),
        "Sprache" to t("Language", "Język", "Lingua", "Langue", "Idioma"),
        "TV-Einstellungen" to t("TV settings", "Ustawienia TV", "Impostazioni TV", "Paramètres TV", "Ajustes de TV"),
        "Systemeinstellungen" to t("System settings", "Ustawienia systemu", "Impostazioni di sistema", "Paramètres système", "Ajustes del sistema"),
        "Home-Taste" to t("Home button", "Przycisk Home", "Tasto Home", "Bouton Accueil", "Botón de inicio"),
        "Eingerichtet" to t("Set up", "Skonfigurowano", "Configurato", "Configuré", "Configurado"),
        "Einrichten" to t("Set up", "Skonfiguruj", "Configura", "Configurer", "Configurar"),
        "Monochrome Apps" to t("Monochrome apps", "Aplikacje monochromatyczne", "App monocromatiche", "Applications monochromes", "Aplicaciones monocromas"),
        "Favoriten-Anzahl" to t("Number of favorites", "Liczba ulubionych", "Numero di preferiti", "Nombre de favoris", "Número de favoritos"),
        "%d Apps in der Favoritenleiste" to t("%d apps in the favorites bar", "%d aplikacji na pasku ulubionych", "%d app nella barra dei preferiti", "%d applications dans la barre des favoris", "%d aplicaciones en la barra de favoritos"),
        "%d Apps" to t("%d apps", "%d aplikacji", "%d app", "%d applications", "%d aplicaciones"),
        "Standard" to t("Default", "Domyślnie", "Predefinito", "Par défaut", "Predeterminado"),
        "Hintergrundbild" to t("Wallpaper", "Tapeta", "Sfondo", "Fond d'écran", "Fondo de pantalla"),
        "Statusleiste" to t("Status bar", "Pasek stanu", "Barra di stato", "Barre d'état", "Barra de estado"),
        "Darstellung" to t("Appearance", "Wygląd", "Aspetto", "Apparence", "Apariencia"),
        "Neu bei Plex anzeigen" to t("Show New on Plex", "Pokaż Nowe w Plex", "Mostra Novità su Plex", "Afficher Nouveau sur Plex", "Mostrar Novedades en Plex"),
        "Plex-Integration" to t("Plex integration", "Integracja z Plex", "Integrazione Plex", "Intégration Plex", "Integración con Plex"),
        "Wetter" to t("Weather", "Pogoda", "Meteo", "Météo", "Tiempo"),
        "Wetter anzeigen" to t("Show weather", "Pokaż pogodę", "Mostra meteo", "Afficher la météo", "Mostrar el tiempo"),
        "Erscheint auf der Startseite, wenn Neu bei Plex aus ist" to t("Appears on the home screen when New on Plex is off", "Pojawia się na ekranie głównym, gdy Nowe w Plex jest wyłączone", "Appare nella schermata iniziale quando Novità su Plex è disattivato", "Apparaît sur l'écran d'accueil lorsque Nouveau sur Plex est désactivé", "Aparece en la pantalla de inicio cuando Novedades en Plex está desactivado"),
        "Ort" to t("Location", "Miejsce", "Località", "Lieu", "Ubicación"),
        "Nicht festgelegt" to t("Not set", "Nie ustawiono", "Non impostata", "Non défini", "Sin definir"),
        "Ortssuche: © OpenStreetMap-Mitwirkende" to t("Place search: © OpenStreetMap contributors", "Wyszukiwanie miejsc: © współtwórcy OpenStreetMap", "Ricerca luoghi: © contributori di OpenStreetMap", "Recherche de lieux : © contributeurs OpenStreetMap", "Búsqueda de lugares: © colaboradores de OpenStreetMap"),
        "Anbieter" to t("Provider", "Dostawca", "Fornitore", "Fournisseur", "Proveedor"),
        "Einheit" to t("Units", "Jednostki", "Unità", "Unités", "Unidades"),
        "Automatisch" to t("Automatic", "Automatycznie", "Automatico", "Automatique", "Automático"),
        "Open-Meteo, bei Ausfall MET Norway" to t("Open-Meteo, MET Norway as fallback", "Open-Meteo, w razie awarii MET Norway", "Open-Meteo, in caso di errore MET Norway", "Open-Meteo, MET Norway en secours", "Open-Meteo, MET Norway como respaldo"),
        "Weltweit · frei und ohne Anmeldung" to t("Worldwide · free, no sign-in", "Cały świat · bezpłatnie, bez logowania", "In tutto il mondo · gratuito, senza accesso", "Monde entier · gratuit, sans inscription", "Todo el mundo · gratis, sin registro"),
        "Weltweit · Wetterdienst hinter yr.no" to t("Worldwide · the service behind yr.no", "Cały świat · serwis stojący za yr.no", "In tutto il mondo · il servizio dietro yr.no", "Monde entier · le service derrière yr.no", "Todo el mundo · el servicio detrás de yr.no"),
        "Stadt oder Postleitzahl" to t("City or postal code", "Miasto lub kod pocztowy", "Città o CAP", "Ville ou code postal", "Ciudad o código postal"),
        "Suchen" to t("Search", "Szukaj", "Cerca", "Rechercher", "Buscar"),
        "Suche …" to t("Searching …", "Szukanie …", "Ricerca …", "Recherche …", "Buscando …"),
        "Suche fehlgeschlagen. Bitte Verbindung prüfen." to t("Search failed. Please check the connection.", "Wyszukiwanie nie powiodło się. Sprawdź połączenie.", "Ricerca non riuscita. Controlla la connessione.", "La recherche a échoué. Vérifiez la connexion.", "La búsqueda falló. Comprueba la conexión."),
        "Keine Orte gefunden" to t("No places found", "Nie znaleziono miejsc", "Nessuna località trovata", "Aucun lieu trouvé", "No se encontraron lugares"),
        "HEUTE" to t("TODAY", "DZIŚ", "OGGI", "AUJOURD'HUI", "HOY"),
        "MORGEN" to t("TOMORROW", "JUTRO", "DOMANI", "DEMAIN", "MAÑANA"),
        "Daten: %s" to t("Data: %s", "Dane: %s", "Dati: %s", "Données : %s", "Datos: %s"),
        "Wetter wird geladen …" to t("Loading weather …", "Ładowanie pogody …", "Caricamento meteo …", "Chargement de la météo …", "Cargando el tiempo …"),
        "Wetter nicht verfügbar" to t("Weather unavailable", "Pogoda niedostępna", "Meteo non disponibile", "Météo indisponible", "Tiempo no disponible"),
        "Regen %d %%" to t("Rain %d %%", "Deszcz %d %%", "Pioggia %d %%", "Pluie %d %%", "Lluvia %d %%"),
        "Wind %.0f %s" to t("Wind %.0f %s", "Wiatr %.0f %s", "Vento %.0f %s", "Vent %.0f %s", "Viento %.0f %s"),
        "Klar" to t("Clear", "Bezchmurnie", "Sereno", "Dégagé", "Despejado"),
        "Teilweise bewölkt" to t("Partly cloudy", "Częściowe zachmurzenie", "Parzialmente nuvoloso", "Partiellement nuageux", "Parcialmente nublado"),
        "Bewölkt" to t("Cloudy", "Pochmurno", "Nuvoloso", "Nuageux", "Nublado"),
        "Nebel" to t("Fog", "Mgła", "Nebbia", "Brouillard", "Niebla"),
        "Nieselregen" to t("Drizzle", "Mżawka", "Pioviggine", "Bruine", "Llovizna"),
        "Regen" to t("Rain", "Deszcz", "Pioggia", "Pluie", "Lluvia"),
        "Starker Regen" to t("Heavy rain", "Ulewa", "Pioggia forte", "Forte pluie", "Lluvia fuerte"),
        "Schneeregen" to t("Sleet", "Deszcz ze śniegiem", "Nevischio", "Neige fondue", "Aguanieve"),
        "Schnee" to t("Snow", "Śnieg", "Neve", "Neige", "Nieve"),
        "Hagel" to t("Hail", "Grad", "Grandine", "Grêle", "Granizo"),
        "Gewitter" to t("Thunderstorm", "Burza", "Temporale", "Orage", "Tormenta"),
        // Statusleiste & Darstellung
        "Sprachsuche anzeigen" to t("Show voice search", "Pokaż wyszukiwanie głosowe", "Mostra ricerca vocale", "Afficher la recherche vocale", "Mostrar búsqueda por voz"),
        "Eingänge anzeigen" to t("Show inputs", "Pokaż wejścia", "Mostra ingressi", "Afficher les entrées", "Mostrar entradas"),
        "Datum" to t("Date", "Data", "Data", "Date", "Fecha"),
        "Uhrzeit" to t("Time", "Godzina", "Ora", "Heure", "Hora"),
        "Netzwerkanzeige" to t("Network indicator", "Wskaźnik sieci", "Indicatore di rete", "Indicateur réseau", "Indicador de red"),
        "Unschärfe" to t("Blur", "Rozmycie", "Sfocatura", "Flou", "Desenfoque"),
        "Schatten" to t("Shadow", "Cień", "Ombra", "Ombre", "Sombra"),
        "Dunkler Hintergrund" to t("Dark background", "Ciemne tło", "Sfondo scuro", "Fond sombre", "Fondo oscuro"),
        "Favoritenleiste & Menüs" to t("Favorites bar & menus", "Pasek ulubionych i menu", "Barra dei preferiti e menu", "Barre des favoris et menus", "Barra de favoritos y menús"),
        "Fokusrahmen anzeigen" to t("Show focus border", "Pokaż ramkę fokusu", "Mostra bordo di focus", "Afficher le cadre de focus", "Mostrar borde de foco"),
        "Stärke des Fokusrahmens" to t("Focus border thickness", "Grubość ramki fokusu", "Spessore del bordo di focus", "Épaisseur du cadre de focus", "Grosor del borde de foco"),
        "Dezent" to t("Subtle", "Delikatna", "Sottile", "Discret", "Sutil"),
        "Mittel" to t("Medium", "Średnia", "Medio", "Moyen", "Medio"),
        "Kräftig" to t("Bold", "Mocna", "Marcato", "Épais", "Grueso"),
        "Sprachsuche" to t("Voice search", "Wyszukiwanie głosowe", "Ricerca vocale", "Recherche vocale", "Búsqueda por voz"),
        "Eingänge" to t("Inputs", "Wejścia", "Ingressi", "Entrées", "Entradas"),
        "Keine Eingänge gefunden" to t("No inputs found", "Nie znaleziono wejść", "Nessun ingresso trovato", "Aucune entrée trouvée", "No se encontraron entradas"),
        // Hintergründe
        "Bild auswählen" to t("Choose image", "Wybierz obraz", "Scegli immagine", "Choisir une image", "Elegir imagen"),
        "%d Einträge" to t("%d items", "%d pozycji", "%d elementi", "%d éléments", "%d elementos"),
        "Alle" to t("All", "Wszystkie", "Tutte", "Toutes", "Todas"),
        "Eigene" to t("Own", "Własne", "Personali", "Personnelles", "Propias"),
        "Durchsuchen" to t("Browse", "Przeglądaj", "Sfoglia", "Parcourir", "Explorar"),
        "Aktuell" to t("Current", "Bieżący", "Attuale", "Actuel", "Actual"),
        "Nordlicht" to t("Northern lights", "Zorza polarna", "Aurora boreale", "Aurore boréale", "Aurora boreal"),
        "Sonnenuntergang" to t("Sunset", "Zachód słońca", "Tramonto", "Coucher de soleil", "Atardecer"),
        "Ozean" to t("Ocean", "Ocean", "Oceano", "Océan", "Océano"),
        "Wald" to t("Forest", "Las", "Foresta", "Forêt", "Bosque"),
        "Lavendel" to t("Lavender", "Lawenda", "Lavanda", "Lavande", "Lavanda"),
        "Mitternacht" to t("Midnight", "Północ", "Mezzanotte", "Minuit", "Medianoche"),
        "Glut" to t("Embers", "Żar", "Brace", "Braises", "Brasas"),
        "Gletscher" to t("Glacier", "Lodowiec", "Ghiacciaio", "Glacier", "Glaciar"),
        "Noch keine eigenen Bilder" to t("No own images yet", "Brak własnych obrazów", "Ancora nessuna immagine personale", "Pas encore d'images personnelles", "Aún no hay imágenes propias"),
        "Über „Durchsuchen“ Bilder vom Fernseher oder USB-Stick importieren – sie erscheinen dann hier." to t("Import images from the TV or a USB stick via “Browse” – they will then appear here.", "Zaimportuj obrazy z telewizora lub pendrive’a przez „Przeglądaj” – pojawią się tutaj.", "Importa immagini dalla TV o da una chiavetta USB con “Sfoglia”: appariranno qui.", "Importez des images depuis la TV ou une clé USB via « Parcourir » – elles apparaîtront ici.", "Importa imágenes del televisor o de un USB con «Explorar»: aparecerán aquí."),
        "Steuerkreuz: navigieren  •  OK: als Hintergrund festlegen  •  Zurück: abbrechen" to t("D-pad: navigate  •  OK: set as wallpaper  •  Back: cancel", "Strzałki: nawigacja  •  OK: ustaw jako tło  •  Wstecz: anuluj", "Frecce: naviga  •  OK: imposta come sfondo  •  Indietro: annulla", "Croix : naviguer  •  OK : définir comme fond  •  Retour : annuler", "Cruceta: navegar  •  OK: usar como fondo  •  Atrás: cancelar"),
        "OK: als Hintergrund festlegen  •  OK lange drücken: löschen  •  Zurück: abbrechen" to t("OK: set as wallpaper  •  Hold OK: delete  •  Back: cancel", "OK: ustaw jako tło  •  Przytrzymaj OK: usuń  •  Wstecz: anuluj", "OK: imposta come sfondo  •  Tieni premuto OK: elimina  •  Indietro: annulla", "OK : définir comme fond  •  Maintenir OK : supprimer  •  Retour : annuler", "OK: usar como fondo  •  Mantener OK: eliminar  •  Atrás: cancelar"),
        "OK: Ordner öffnen / Bild importieren  •  Zurück: Ordner zurück" to t("OK: open folder / import image  •  Back: folder up", "OK: otwórz folder / importuj obraz  •  Wstecz: folder wyżej", "OK: apri cartella / importa immagine  •  Indietro: cartella superiore", "OK : ouvrir le dossier / importer l'image  •  Retour : dossier parent", "OK: abrir carpeta / importar imagen  •  Atrás: carpeta superior"),
        "OK: in „Eigene“ importieren und als Hintergrund festlegen" to t("OK: import into “Own” and set as wallpaper", "OK: importuj do „Własne” i ustaw jako tło", "OK: importa in “Personali” e imposta come sfondo", "OK : importer dans « Personnelles » et définir comme fond", "OK: importar a «Propias» y usar como fondo"),
        "Kein Speicher gefunden" to t("No storage found", "Nie znaleziono pamięci", "Nessuna memoria trovata", "Aucun stockage trouvé", "No se encontró almacenamiento"),
        "Keine Bilder oder Ordner hier" to t("No images or folders here", "Brak obrazów i folderów", "Nessuna immagine o cartella qui", "Aucune image ni dossier ici", "No hay imágenes ni carpetas aquí"),
        "TV – interner Speicher" to t("TV – internal storage", "TV – pamięć wewnętrzna", "TV – memoria interna", "TV – stockage interne", "TV – almacenamiento interno"),
        "Zugriff auf Medien erforderlich" to t("Media access required", "Wymagany dostęp do multimediów", "Accesso ai media necessario", "Accès aux médias requis", "Se requiere acceso a los archivos"),
        // Alle Apps & App-Menü
        "Alle Apps" to t("All apps", "Wszystkie aplikacje", "Tutte le app", "Toutes les applications", "Todas las aplicaciones"),
        "Favoriten" to t("Favorites", "Ulubione", "Preferiti", "Favoris", "Favoritos"),
        "Ausgeblendete Apps" to t("Hidden apps", "Ukryte aplikacje", "App nascoste", "Applications masquées", "Aplicaciones ocultas"),
        "Zurück" to t("Back", "Wstecz", "Indietro", "Retour", "Atrás"),
        "Öffnen" to t("Open", "Otwórz", "Apri", "Ouvrir", "Abrir"),
        "Neu anordnen" to t("Reorder", "Zmień kolejność", "Riordina", "Réorganiser", "Reordenar"),
        "Zu Favoriten hinzufügen" to t("Add to favorites", "Dodaj do ulubionych", "Aggiungi ai preferiti", "Ajouter aux favoris", "Añadir a favoritos"),
        "Aus Favoriten entfernen" to t("Remove from favorites", "Usuń z ulubionych", "Rimuovi dai preferiti", "Retirer des favoris", "Quitar de favoritos"),
        "Leiste voll (%d Plätze)" to t("Bar full (%d slots)", "Pasek pełny (%d miejsc)", "Barra piena (%d posti)", "Barre pleine (%d places)", "Barra llena (%d huecos)"),
        "Ausblenden" to t("Hide", "Ukryj", "Nascondi", "Masquer", "Ocultar"),
        "Einblenden" to t("Show", "Pokaż", "Mostra", "Afficher", "Mostrar"),
        "App-Info" to t("App info", "Informacje o aplikacji", "Info app", "Infos sur l'application", "Información de la app"),
        "Deinstallieren" to t("Uninstall", "Odinstaluj", "Disinstalla", "Désinstaller", "Desinstalar"),
        "App hinzufügen" to t("Add app", "Dodaj aplikację", "Aggiungi app", "Ajouter une application", "Añadir aplicación"),
        "Apps werden geladen …" to t("Loading apps …", "Ładowanie aplikacji …", "Caricamento app …", "Chargement des applications …", "Cargando aplicaciones …"),
        "Keine ausgeblendeten Apps." to t("No hidden apps.", "Brak ukrytych aplikacji.", "Nessuna app nascosta.", "Aucune application masquée.", "No hay aplicaciones ocultas."),
        "Noch keine Favoriten. Halte OK auf einer App gedrückt, um sie anzuheften." to t("No favorites yet. Hold OK on an app to pin it.", "Brak ulubionych. Przytrzymaj OK na aplikacji, aby ją przypiąć.", "Ancora nessun preferito. Tieni premuto OK su un'app per fissarla.", "Pas encore de favoris. Maintenez OK sur une application pour l'épingler.", "Aún no hay favoritos. Mantén OK en una app para fijarla."),
        "◀ ▶  verschieben      OK  fertig" to t("◀ ▶  move      OK  done", "◀ ▶  przesuń      OK  gotowe", "◀ ▶  sposta      OK  fatto", "◀ ▶  déplacer      OK  terminé", "◀ ▶  mover      OK  listo"),
        "Kann nicht geöffnet werden" to t("Cannot be opened", "Nie można otworzyć", "Impossibile aprire", "Impossible d'ouvrir", "No se puede abrir"),
        "Home-Taste einrichten" to t("Set up home button", "Skonfiguruj przycisk Home", "Configura tasto Home", "Configurer le bouton Accueil", "Configurar botón de inicio"),
        // Plex
        "NEU BEI PLEX · " to t("NEW ON PLEX · ", "NOWE W PLEX · ", "NOVITÀ SU PLEX · ", "NOUVEAU SUR PLEX · ", "NOVEDADES EN PLEX · "),
        "WEITERSCHAUEN · " to t("CONTINUE WATCHING · ", "OGLĄDAJ DALEJ · ", "CONTINUA A GUARDARE · ", "REPRENDRE · ", "SEGUIR VIENDO · "),
        "Film" to t("Movie", "Film", "Film", "Film", "Película"),
        "Serie" to t("Series", "Serial", "Serie", "Série", "Serie"),
        "Folge" to t("Episode", "Odcinek", "Episodio", "Épisode", "Episodio"),
        "noch " to t("", "jeszcze ", "ancora ", "encore ", "quedan "),
        "%d Std. %d Min." to t("%d h %d min", "%d godz. %d min", "%d h %d min", "%d h %d min", "%d h %d min"),
        "%d Min." to t("%d min", "%d min", "%d min", "%d min", "%d min"),
        "OK: in Plex öffnen   ◀ ▶ blättern" to t("OK: open in Plex   ◀ ▶ browse", "OK: otwórz w Plex   ◀ ▶ przeglądaj", "OK: apri in Plex   ◀ ▶ scorri", "OK : ouvrir dans Plex   ◀ ▶ parcourir", "OK: abrir en Plex   ◀ ▶ pasar"),
        "Zuletzt aktualisiert: " to t("Last updated: ", "Ostatnia aktualizacja: ", "Ultimo aggiornamento: ", "Dernière mise à jour : ", "Última actualización: "),
        "Aktualisieren" to t("Refresh", "Odśwież", "Aggiorna", "Actualiser", "Actualizar"),
        "Plex-App ist nicht installiert" to t("Plex app is not installed", "Aplikacja Plex nie jest zainstalowana", "L'app Plex non è installata", "L'application Plex n'est pas installée", "La app Plex no está instalada"),
        // Home-Taste
        "Bedienungshilfe „Amoenus Home-Taste“" to t("Accessibility service “Amoenus Home button”", "Ułatwienie dostępu „Amoenus Home”", "Servizio di accessibilità “Tasto Home Amoenus”", "Service d'accessibilité « Bouton Accueil Amoenus »", "Servicio de accesibilidad «Botón de inicio Amoenus»"),
        "Ein" to t("On", "Wł.", "On", "Activé", "Activado"),
        "Aus. Auswählen öffnet die Bedienungshilfen (falls vorhanden)." to t("Off. Selecting opens the accessibility settings (if available).", "Wył. Wybranie otwiera ułatwienia dostępu (jeśli dostępne).", "Off. Selezionando si aprono le impostazioni di accessibilità (se disponibili).", "Désactivé. Sélectionner ouvre les paramètres d'accessibilité (si disponibles).", "Desactivado. Al seleccionarlo se abren los ajustes de accesibilidad (si existen)."),
        "Die Home-Taste öffnet noch den Original-Launcher." to t("The home button still opens the original launcher.", "Przycisk Home wciąż otwiera oryginalny launcher.", "Il tasto Home apre ancora il launcher originale.", "Le bouton Accueil ouvre encore le lanceur d'origine.", "El botón de inicio aún abre el launcher original."),
        "✓ Eingerichtet: Amoenus ist der Standard-Launcher." to t("✓ Set up: Amoenus is the default launcher.", "✓ Skonfigurowano: Amoenus jest domyślnym launcherem.", "✓ Configurato: Amoenus è il launcher predefinito.", "✓ Configuré : Amoenus est le lanceur par défaut.", "✓ Configurado: Amoenus es el launcher predeterminado."),
        "✓ Eingerichtet: Die Bedienungshilfe leitet die Home-Taste zu Amoenus." to t("✓ Set up: the accessibility service sends the home button to Amoenus.", "✓ Skonfigurowano: ułatwienie dostępu kieruje przycisk Home do Amoenus.", "✓ Configurato: il servizio di accessibilità indirizza il tasto Home ad Amoenus.", "✓ Configuré : le service d'accessibilité redirige le bouton Accueil vers Amoenus.", "✓ Configurado: el servicio de accesibilidad envía el botón de inicio a Amoenus."),
        "Manche Boxen (z. B. Xiaomi Mi Box) haben keine Seite für Bedienungshilfen. " to t("Some boxes (e.g. Xiaomi Mi Box) have no accessibility page. ", "Niektóre przystawki (np. Xiaomi Mi Box) nie mają strony ułatwień dostępu. ", "Alcuni box (es. Xiaomi Mi Box) non hanno la pagina di accessibilità. ", "Certains boîtiers (p. ex. Xiaomi Mi Box) n'ont pas de page d'accessibilité. ", "Algunos dispositivos (p. ej. Xiaomi Mi Box) no tienen página de accesibilidad. "),
        "Dann einmalig vom Computer per ADB einschalten:" to t("Then enable it once from a computer via ADB:", "Wtedy włącz jednorazowo z komputera przez ADB:", "In tal caso attivalo una volta dal computer tramite ADB:", "Activez-le alors une fois depuis un ordinateur via ADB :", "Actívalo entonces una vez desde un ordenador por ADB:"),
    )
}

/** Kurzform für die Oberfläche. */
fun tr(de: String) = I18n.tr(de)
