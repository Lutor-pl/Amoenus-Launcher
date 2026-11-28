// Amoenus Launcher
// Copyright © 2026 Lutor (https://github.com/Lutor-pl)

package app.amoenus.launcher

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import java.util.Locale
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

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
        sp = context.getSharedPreferences("launcher" + Profiles.suffix, Context.MODE_PRIVATE)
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
        "Windig" to t("Windy", "Wietrznie", "Ventoso", "Venteux", "Ventoso"),
        "Kanäle" to t("Channels", "Kanały", "Canali", "Chaînes", "Canales"),
        "Apps-Design" to t("App design", "Wygląd aplikacji", "Design app", "Design des applications", "Diseño de apps"),
        "Monochrome Apps" to t("Monochrome apps", "Aplikacje monochromatyczne", "App monocromatiche", "Applications monochromes", "Aplicaciones monocromas"),
        "Originale App-Farben" to t("Original app colours", "Oryginalne kolory aplikacji", "Colori originali delle app", "Couleurs d'origine", "Colores originales"),
        "Weiße Kacheln, dunkles Logo · 80 % Deckkraft" to t("White tiles, dark logo · 80 % opacity", "Białe kafelki, ciemne logo · 80 % krycia", "Riquadri bianchi, logo scuro · 80 % opacità", "Tuiles blanches, logo sombre · 80 % d'opacité", "Mosaicos blancos, logo oscuro · 80 % opacidad"),
        "OK: Ordner öffnen / Foto auswählen  •  Zurück: Ordner zurück" to t("OK: open folder / select photo  •  Back: folder up", "OK: otwórz folder / wybierz zdjęcie  •  Wstecz: folder wyżej", "OK: apri cartella / seleziona foto  •  Indietro: cartella superiore", "OK : ouvrir le dossier / choisir la photo  •  Retour : dossier parent", "OK: abrir carpeta / elegir foto  •  Atrás: carpeta superior"),
        "Importieren" to t("Import", "Importuj", "Importa", "Importer", "Importar"),
        "Importieren (%d)" to t("Import (%d)", "Importuj (%d)", "Importa (%d)", "Importer (%d)", "Importar (%d)"),
        "Alle auswählen" to t("Select all", "Zaznacz wszystko", "Seleziona tutto", "Tout sélectionner", "Seleccionar todo"),
        "Auswahl aufheben" to t("Clear selection", "Odznacz wszystko", "Deseleziona", "Tout désélectionner", "Quitar selección"),
        "OK auf ein Foto: auswählen · dann „Importieren“ → kommt nach „Eigene“" to t("OK on a photo: select · then “Import” → goes to “Own”", "OK na zdjęciu: zaznacz · potem „Importuj” → trafia do „Własne”", "OK su una foto: seleziona · poi «Importa» → va in «Personali»", "OK sur une photo : sélectionner · puis « Importer » → dans « Perso »", "OK en una foto: seleccionar · luego «Importar» → va a «Propias»"),
        "OK: auswählen / abwählen  •  Zurück: Auswahl beenden" to t("OK: select / deselect  •  Back: end selection", "OK: zaznacz / odznacz  •  Wstecz: zakończ wybór", "OK: seleziona / deseleziona  •  Indietro: termina selezione", "OK : sélectionner / désélectionner  •  Retour : terminer", "OK: seleccionar / quitar  •  Atrás: terminar selección"),
        "OK: als Hintergrund festlegen  •  OK 2 s halten: Fotos zum Löschen auswählen" to t("OK: set as background  •  Hold OK 2 s: select photos to delete", "OK: ustaw jako tło  •  Przytrzymaj OK 2 s: wybierz zdjęcia do usunięcia", "OK: imposta come sfondo  •  Tieni OK 2 s: scegli foto da eliminare", "OK : définir comme fond  •  OK 2 s : choisir des photos à supprimer", "OK: poner como fondo  •  Mantén OK 2 s: elegir fotos para borrar"),
        "Löschen (%d)" to t("Delete (%d)", "Usuń (%d)", "Elimina (%d)", "Supprimer (%d)", "Eliminar (%d)"),
        "OK: Foto auswählen / abwählen · „Löschen“ entfernt die markierten Fotos aus „Eigene“" to t("OK: select / deselect photo · “Delete” removes the marked photos from “Own”", "OK: zaznacz / odznacz · „Usuń” usuwa zaznaczone zdjęcia z „Własne”", "OK: seleziona / deseleziona · «Elimina» rimuove le foto segnate da «Personali»", "OK : sélectionner / désélectionner · « Supprimer » retire les photos de « Perso »", "OK: seleccionar / quitar · «Eliminar» borra las fotos marcadas de «Propias»"),
        "Wetterdaten: Deutscher Wetterdienst (Deutschland) · MET Norway (weltweit)" to t("Weather data: Deutscher Wetterdienst (Germany) · MET Norway (worldwide)", "Dane pogodowe: Deutscher Wetterdienst (Niemcy) · MET Norway (cały świat)", "Dati meteo: Deutscher Wetterdienst (Germania) · MET Norway (mondo)", "Données météo : Deutscher Wetterdienst (Allemagne) · MET Norway (monde)", "Datos meteorológicos: Deutscher Wetterdienst (Alemania) · MET Norway (mundial)"),
        "Lupe" to t("Magnifier", "Lupa", "Lente", "Loupe", "Lupa"),
        "App-Kacheln wölben sich beim Auswählen" to t("App tiles bulge when selected", "Kafelki uwypuklają się po wybraniu", "I riquadri si incurvano quando selezionati", "Les tuiles se bombent à la sélection", "Los mosaicos se abomban al seleccionarlos"),
        "Kacheln in Menüs & Symbole der Statusleiste" to t("Menu tiles & status bar icons", "Kafelki menu i ikony paska stanu", "Riquadri dei menu e icone della barra di stato", "Tuiles des menus et icônes de la barre d'état", "Mosaicos de menús e iconos de la barra de estado"),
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
        "Schließen" to t("Close", "Zamknij", "Chiudi", "Fermer", "Cerrar"),
        "Abbrechen" to t("Cancel", "Anuluj", "Annulla", "Annuler", "Cancelar"),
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
        "Home-Taste" to t("Home button", "Przycisk Home", "Tasto Home", "Bouton Accueil", "Botón de inicio"),
        "Monochrome Apps" to t("Monochrome apps", "Aplikacje monochromatyczne", "App monocromatiche", "Applications monochromes", "Aplicaciones monocromas"),
        "Favoriten-Anzahl" to t("Number of favorites", "Liczba ulubionych", "Numero di preferiti", "Nombre de favoris", "Número de favoritos"),
        "%d Apps in der Favoritenleiste" to t("%d apps in the favorites bar", "%d aplikacji na pasku ulubionych", "%d app nella barra dei preferiti", "%d applications dans la barre des favoris", "%d aplicaciones en la barra de favoritos"),
        "%d Apps" to t("%d apps", "%d aplikacji", "%d app", "%d applications", "%d aplicaciones"),
        "Standard" to t("Default", "Domyślnie", "Predefinito", "Par défaut", "Predeterminado"),
        "Hintergrundbild" to t("Wallpaper", "Tapeta", "Sfondo", "Fond d'écran", "Fondo de pantalla"),
        "Statusleiste" to t("Status bar", "Pasek stanu", "Barra di stato", "Barre d'état", "Barra de estado"),
        "Darstellung" to t("Appearance", "Wygląd", "Aspetto", "Apparence", "Apariencia"),
        "Plex-Kanäle" to t("Plex channels", "Kanały Plex", "Canali Plex", "Chaînes Plex", "Canales de Plex"),
        "Plex Weiterschauen" to t("Plex Continue watching", "Plex – oglądaj dalej", "Plex – continua a guardare", "Plex – reprendre", "Plex – seguir viendo"),
        "Wetter" to t("Weather", "Pogoda", "Meteo", "Météo", "Tiempo"),
        "Wetter anzeigen" to t("Show weather", "Pokaż pogodę", "Mostra meteo", "Afficher la météo", "Mostrar el tiempo"),
        "Ort" to t("Location", "Miejsce", "Località", "Lieu", "Ubicación"),
        "Nicht festgelegt" to t("Not set", "Nie ustawiono", "Non impostata", "Non défini", "Sin definir"),
        "Ortssuche: © OpenStreetMap-Mitwirkende" to t("Place search: © OpenStreetMap contributors", "Wyszukiwanie miejsc: © współtwórcy OpenStreetMap", "Ricerca luoghi: © contributori di OpenStreetMap", "Recherche de lieux : © contributeurs OpenStreetMap", "Búsqueda de lugares: © colaboradores de OpenStreetMap"),
        "Einheit" to t("Units", "Jednostki", "Unità", "Unités", "Unidades"),
        "Stadt oder Postleitzahl" to t("City or postal code", "Miasto lub kod pocztowy", "Città o CAP", "Ville ou code postal", "Ciudad o código postal"),
        "Suchen" to t("Search", "Szukaj", "Cerca", "Rechercher", "Buscar"),
        "Suche …" to t("Searching …", "Szukanie …", "Ricerca …", "Recherche …", "Buscando …"),
        "Suche fehlgeschlagen. Bitte Verbindung prüfen." to t("Search failed. Please check the connection.", "Wyszukiwanie nie powiodło się. Sprawdź połączenie.", "Ricerca non riuscita. Controlla la connessione.", "La recherche a échoué. Vérifiez la connexion.", "La búsqueda falló. Comprueba la conexión."),
        "Keine Orte gefunden" to t("No places found", "Nie znaleziono miejsc", "Nessuna località trovata", "Aucun lieu trouvé", "No se encontraron lugares"),
        "HEUTE" to t("TODAY", "DZIŚ", "OGGI", "AUJOURD'HUI", "HOY"),
        "MORGEN" to t("TOMORROW", "JUTRO", "DOMANI", "DEMAIN", "MAÑANA"),
        "Wetter wird geladen …" to t("Loading weather …", "Ładowanie pogody …", "Caricamento meteo …", "Chargement de la météo …", "Cargando el tiempo …"),
        "Wetter nicht verfügbar" to t("Weather unavailable", "Pogoda niedostępna", "Meteo non disponibile", "Météo indisponible", "Tiempo no disponible"),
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
        "Dunkler Hintergrund" to t("Dark background", "Ciemne tło", "Sfondo scuro", "Fond sombre", "Fondo oscuro"),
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
        "Kein Speicher gefunden" to t("No storage found", "Nie znaleziono pamięci", "Nessuna memoria trovata", "Aucun stockage trouvé", "No se encontró almacenamiento"),
        "Keine Bilder oder Ordner hier" to t("No images or folders here", "Brak obrazów i folderów", "Nessuna immagine o cartella qui", "Aucune image ni dossier ici", "No hay imágenes ni carpetas aquí"),
        "TV – interner Speicher" to t("TV – internal storage", "TV – pamięć wewnętrzna", "TV – memoria interna", "TV – stockage interne", "TV – almacenamiento interno"),
        "Zugriff auf Medien erforderlich" to t("Media access required", "Wymagany dostęp do multimediów", "Accesso ai media necessario", "Accès aux médias requis", "Se requiere acceso a los archivos"),
        // Alle Apps & App-Menü
        "Alle Apps" to t("All apps", "Wszystkie aplikacje", "Tutte le app", "Toutes les applications", "Todas las aplicaciones"),
        "Favoriten" to t("Favorites", "Ulubione", "Preferiti", "Favoris", "Favoritos"),
        "Ausgeblendete Apps" to t("Hidden apps", "Ukryte aplikacje", "App nascoste", "Applications masquées", "Aplicaciones ocultas"),
        "Öffnen" to t("Open", "Otwórz", "Apri", "Ouvrir", "Abrir"),
        "Neu anordnen" to t("Reorder", "Zmień kolejność", "Riordina", "Réorganiser", "Reordenar"),
        "Zu Favoriten hinzufügen" to t("Add to favorites", "Dodaj do ulubionych", "Aggiungi ai preferiti", "Ajouter aux favoris", "Añadir a favoritos"),
        "Aus Favoriten entfernen" to t("Remove from favorites", "Usuń z ulubionych", "Rimuovi dai preferiti", "Retirer des favoris", "Quitar de favoritos"),
        "Leiste voll (%d Plätze)" to t("Bar full (%d slots)", "Pasek pełny (%d miejsc)", "Barra piena (%d posti)", "Barre pleine (%d places)", "Barra llena (%d huecos)"),
        "Ausblenden" to t("Hide", "Ukryj", "Nascondi", "Masquer", "Ocultar"),
        "Einblenden" to t("Show", "Pokaż", "Mostra", "Afficher", "Mostrar"),
        "App-Info" to t("App info", "Informacje o aplikacji", "Info app", "Infos sur l'application", "Información de la app"),
        "Deinstallieren" to t("Uninstall", "Odinstaluj", "Disinstalla", "Désinstaller", "Desinstalar"),
        "Apps werden geladen …" to t("Loading apps …", "Ładowanie aplikacji …", "Caricamento app …", "Chargement des applications …", "Cargando aplicaciones …"),
        "Keine ausgeblendeten Apps." to t("No hidden apps.", "Brak ukrytych aplikacji.", "Nessuna app nascosta.", "Aucune application masquée.", "No hay aplicaciones ocultas."),
        "Noch keine Favoriten. Halte OK auf einer App gedrückt, um sie anzuheften." to t("No favorites yet. Hold OK on an app to pin it.", "Brak ulubionych. Przytrzymaj OK na aplikacji, aby ją przypiąć.", "Ancora nessun preferito. Tieni premuto OK su un'app per fissarla.", "Pas encore de favoris. Maintenez OK sur une application pour l'épingler.", "Aún no hay favoritos. Mantén OK en una app para fijarla."),
        "◀ ▶  verschieben      OK  fertig" to t("◀ ▶  move      OK  done", "◀ ▶  przesuń      OK  gotowe", "◀ ▶  sposta      OK  fatto", "◀ ▶  déplacer      OK  terminé", "◀ ▶  mover      OK  listo"),
        "Kann nicht geöffnet werden" to t("Cannot be opened", "Nie można otworzyć", "Impossibile aprire", "Impossible d'ouvrir", "No se puede abrir"),
        "Home-Taste einrichten" to t("Set up home button", "Skonfiguruj przycisk Home", "Configura tasto Home", "Configurer le bouton Accueil", "Configurar botón de inicio"),
        // Plex
        "%d Std. %d Min." to t("%d h %d min", "%d godz. %d min", "%d h %d min", "%d h %d min", "%d h %d min"),
        "%d Min." to t("%d min", "%d min", "%d min", "%d min", "%d min"),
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
        // Neu in 1.0.8: Info, Benutzer, Plex-Anmeldung
        "Info" to t("Info", "Informacje", "Info", "Infos", "Información"),
        "lateinisch für „lieblich, anmutig“" to t("Latin for “lovely, graceful”", "po łacinie „uroczy, wdzięczny”", "in latino “ameno, leggiadro”", "« charmant, gracieux » en latin", "en latín «agradable, grácil»"),
        "Version" to t("Version", "Wersja", "Versione", "Version", "Versión"),
        "Für alle, die mit ihrem Launcher unzufrieden sind." to t("For everyone who is unhappy with their launcher.", "Dla wszystkich, którzy są niezadowoleni ze swojego launchera.", "Per chi non è soddisfatto del proprio launcher.", "Pour tous ceux qui ne sont pas satisfaits de leur lanceur.", "Para todos los que no están contentos con su launcher."),
        "Entstanden, weil mir die üblichen Startseiten zu voll, zu langsam und zu werbelastig waren: schön, einfach zu bedienen und nur das, was du wirklich schauen willst." to t("Made because the usual home screens were too cluttered, too slow and too full of ads for me: beautiful, easy to use and only what you really want to watch.", "Powstał, bo zwykłe ekrany startowe były dla mnie zbyt zatłoczone, zbyt wolne i pełne reklam: ładny, prosty w obsłudze i tylko to, co naprawdę chcesz oglądać.", "Nato perché le solite schermate iniziali erano troppo piene, lente e piene di pubblicità: bello, semplice da usare e solo ciò che vuoi davvero guardare.", "Né parce que les écrans d'accueil habituels étaient trop chargés, trop lents et trop pleins de pubs : beau, simple à utiliser et seulement ce que vous voulez vraiment regarder.", "Nació porque las pantallas de inicio habituales me parecían demasiado llenas, lentas y con demasiada publicidad: bonito, fácil de usar y solo lo que de verdad quieres ver."),
        "Mit besonderem Fokus auf Plex." to t("With a special focus on Plex.", "Ze szczególnym naciskiem na Plex.", "Con un'attenzione particolare a Plex.", "Avec un accent particulier sur Plex.", "Con un enfoque especial en Plex."),
        "Neue Filme und Serien groß auf der Startseite, Weiterschauen mit einem Druck auf OK – direkt an der richtigen Stelle." to t("New movies and shows big on the home screen, continue watching with one press of OK – right where you left off.", "Nowe filmy i seriale w dużym formacie na ekranie startowym, oglądanie dalej jednym naciśnięciem OK – dokładnie od miejsca, w którym skończyłeś.", "Nuovi film e serie in grande sulla schermata iniziale, continua a guardare con un solo OK – esattamente dove avevi lasciato.", "Nouveaux films et séries en grand sur l'écran d'accueil, reprise de la lecture d'un simple appui sur OK – là où vous vous étiez arrêté.", "Nuevas películas y series en grande en la pantalla de inicio, seguir viendo con solo pulsar OK – justo donde lo dejaste."),
        "Plex-Kanäle: Neu bei Plex und Plex Weiterschauen" to t("Plex channels: New on Plex and Plex Continue watching", "Kanały Plex: Nowości w Plex i Plex Oglądaj dalej", "Canali Plex: Novità su Plex e Plex Continua a guardare", "Chaînes Plex : Nouveau sur Plex et Plex Reprendre", "Canales de Plex: Novedades en Plex y Plex Seguir viendo"),
        "Favoritenleiste mit 3 bis 8 Apps" to t("Favorites bar with 3 to 8 apps", "Pasek ulubionych z 3 do 8 aplikacjami", "Barra dei preferiti con da 3 a 8 app", "Barre de favoris de 3 à 8 applis", "Barra de favoritos con 3 a 8 apps"),
        "Benutzerprofile für die ganze Familie, mit PIN" to t("User profiles for the whole family, with PIN", "Profile użytkowników dla całej rodziny, z PIN-em", "Profili utente per tutta la famiglia, con PIN", "Profils utilisateur pour toute la famille, avec code PIN", "Perfiles de usuario para toda la familia, con PIN"),
        "Eigene Fotos als Hintergrund (TV oder USB)" to t("Your own photos as background (TV or USB)", "Własne zdjęcia jako tło (TV lub USB)", "Le tue foto come sfondo (TV o USB)", "Vos propres photos en fond d'écran (TV ou USB)", "Tus propias fotos como fondo (TV o USB)"),
        "Wetter für heute und morgen" to t("Weather for today and tomorrow", "Pogoda na dziś i jutro", "Meteo per oggi e domani", "Météo pour aujourd'hui et demain", "El tiempo para hoy y mañana"),
        "Eingänge wie HDMI und Antenne" to t("Inputs like HDMI and antenna", "Wejścia takie jak HDMI i antena", "Ingressi come HDMI e antenna", "Entrées comme HDMI et antenne", "Entradas como HDMI y antena"),
        "Sechs Sprachen · ohne Werbung, ohne Datensammeln" to t("Six languages · no ads, no data collection", "Sześć języków · bez reklam, bez zbierania danych", "Sei lingue · senza pubblicità, senza raccolta dati", "Six langues · sans pub, sans collecte de données", "Seis idiomas · sin anuncios, sin recopilar datos"),
        "Viel Freude beim Schauen!" to t("Enjoy watching!", "Miłego oglądania!", "Buona visione!", "Bon visionnage !", "¡Que lo disfrutes!"),
        "Trinkgeld geben" to t("Leave a tip", "Daj napiwek", "Lascia una mancia", "Laisser un pourboire", "Dejar una propina"),
        "Amoenus ist kostenlos und bleibt es auch. Wenn er dir gefällt, freue ich mich über ein kleines Trinkgeld." to t("Amoenus is free and will stay free. If you like it, I'd be happy about a small tip.", "Amoenus jest darmowy i taki pozostanie. Jeśli ci się podoba, ucieszę się z małego napiwku.", "Amoenus è gratuito e lo resterà. Se ti piace, una piccola mancia mi farebbe piacere.", "Amoenus est gratuit et le restera. S'il vous plaît, un petit pourboire me ferait plaisir.", "Amoenus es gratis y lo seguirá siendo. Si te gusta, me alegrará una pequeña propina."),
        "Freiwillig – schaltet keine zusätzlichen Funktionen frei." to t("Voluntary – does not unlock any extra features.", "Dobrowolnie – nie odblokowuje żadnych dodatkowych funkcji.", "Facoltativa – non sblocca funzioni aggiuntive.", "Facultatif – ne débloque aucune fonction supplémentaire.", "Voluntaria – no desbloquea funciones adicionales."),
        "Alle Funktionen sind für alle gleich." to t("All features are the same for everyone.", "Wszystkie funkcje są takie same dla wszystkich.", "Tutte le funzioni sono uguali per tutti.", "Toutes les fonctions sont les mêmes pour tous.", "Todas las funciones son iguales para todos."),
        "Trinkgeld ist in dieser Version noch nicht verfügbar." to t("Tips are not available in this version yet.", "Napiwki nie są jeszcze dostępne w tej wersji.", "Le mance non sono ancora disponibili in questa versione.", "Les pourboires ne sont pas encore disponibles dans cette version.", "Las propinas aún no están disponibles en esta versión."),
        "Per PayPal – QR-Code mit dem Handy scannen" to t("Via PayPal – scan the QR code with your phone", "Przez PayPal – zeskanuj kod QR telefonem", "Con PayPal – scansiona il codice QR con il telefono", "Via PayPal – scannez le code QR avec votre téléphone", "Por PayPal – escanea el código QR con el móvil"),
        "ein Kaffee" to t("a coffee", "kawa", "un caffè", "un café", "un café"),
        "eine Pizza" to t("a pizza", "pizza", "una pizza", "une pizza", "una pizza"),
        "ein Kinoabend" to t("a movie night", "wieczór w kinie", "una serata al cinema", "une soirée ciné", "una noche de cine"),
        "Eigener Betrag" to t("Custom amount", "Własna kwota", "Importo libero", "Montant libre", "Importe propio"),
        "selbst eintragen" to t("enter yourself", "wpisz sam", "inseriscilo tu", "à saisir", "introdúcelo tú"),
        "Bitte in PayPal „Freunde und Familie“ wählen." to t("Please choose “Friends and Family” in PayPal.", "Wybierz w PayPal „Przyjaciele i rodzina”.", "In PayPal scegli “Amici e familiari”.", "Dans PayPal, choisissez « Amis et famille ».", "En PayPal, elige «Amigos y familiares»."),
        "Danke, dass du Amoenus unterstützt!" to t("Thank you for supporting Amoenus!", "Dziękuję, że wspierasz Amoenus!", "Grazie per sostenere Amoenus!", "Merci de soutenir Amoenus !", "¡Gracias por apoyar Amoenus!"),
        "%d € Trinkgeld" to t("€%d tip", "Napiwek %d €", "Mancia di %d €", "Pourboire de %d €", "Propina de %d €"),
        "Mit der Handy-Kamera scannen – PayPal öffnet sich mit dem Betrag." to t("Scan with your phone camera – PayPal opens with the amount.", "Zeskanuj aparatem telefonu – PayPal otworzy się z kwotą.", "Scansiona con la fotocamera del telefono – PayPal si apre con l'importo.", "Scannez avec l'appareil photo du téléphone – PayPal s'ouvre avec le montant.", "Escanea con la cámara del móvil – PayPal se abre con el importe."),
        "PIN für %s" to t("PIN for %s", "PIN dla %s", "PIN per %s", "Code PIN pour %s", "PIN para %s"),
        "PIN festlegen" to t("Set PIN", "Ustaw PIN", "Imposta PIN", "Définir le code PIN", "Establecer PIN"),
        "Benutzer" to t("Users", "Użytkownicy", "Utenti", "Utilisateurs", "Usuarios"),
        "Über Amoenus · Trinkgeld" to t("About Amoenus · Tip", "O Amoenus · Napiwek", "Informazioni su Amoenus · Mancia", "À propos d'Amoenus · Pourboire", "Acerca de Amoenus · Propina"),
        "Benutzerprofile" to t("User profiles", "Profile użytkowników", "Profili utente", "Profils utilisateur", "Perfiles de usuario"),
        "Ein Profil für alle" to t("One profile for everyone", "Jeden profil dla wszystkich", "Un profilo per tutti", "Un profil pour tous", "Un perfil para todos"),
        "Aktueller Benutzer" to t("Current user", "Bieżący użytkownik", "Utente attuale", "Utilisateur actuel", "Usuario actual"),
        "Benutzer anlegen" to t("Add user", "Dodaj użytkownika", "Aggiungi utente", "Ajouter un utilisateur", "Añadir usuario"),
        "Benutzer verwalten" to t("Manage users", "Zarządzaj użytkownikami", "Gestisci utenti", "Gérer les utilisateurs", "Gestionar usuarios"),
        "Name, Bild, PIN, löschen" to t("Name, picture, PIN, delete", "Imię, zdjęcie, PIN, usuń", "Nome, immagine, PIN, elimina", "Nom, image, code PIN, supprimer", "Nombre, imagen, PIN, eliminar"),
        "Auswahl beim Einschalten" to t("Choose on startup", "Wybór przy włączaniu", "Scelta all'accensione", "Choix au démarrage", "Elegir al encender"),
        "Beim Einschalten erst „Wer schaut gerade?“" to t("Show “Who's watching?” on startup", "Przy włączaniu najpierw „Kto teraz ogląda?”", "All'accensione prima “Chi sta guardando?”", "Au démarrage, d'abord « Qui regarde ? »", "Al encender, primero «¿Quién está viendo?»"),
        "Benutzer wechseln" to t("Switch user", "Zmień użytkownika", "Cambia utente", "Changer d'utilisateur", "Cambiar de usuario"),
        "aktiv" to t("active", "aktywny", "attivo", "actif", "activo"),
        "mit PIN" to t("with PIN", "z PIN-em", "con PIN", "avec code PIN", "con PIN"),
        "Name und Bild ändern" to t("Change name and picture", "Zmień imię i zdjęcie", "Cambia nome e immagine", "Modifier le nom et l'image", "Cambiar nombre e imagen"),
        "PIN ändern" to t("Change PIN", "Zmień PIN", "Cambia PIN", "Modifier le code PIN", "Cambiar PIN"),
        "PIN entfernen" to t("Remove PIN", "Usuń PIN", "Rimuovi PIN", "Supprimer le code PIN", "Quitar PIN"),
        "Wirklich löschen? Nochmals OK" to t("Really delete? Press OK again", "Na pewno usunąć? Naciśnij OK ponownie", "Eliminare davvero? Premi di nuovo OK", "Vraiment supprimer ? Appuyez encore sur OK", "¿Eliminar de verdad? Pulsa OK otra vez"),
        "Benutzer löschen" to t("Delete user", "Usuń użytkownika", "Elimina utente", "Supprimer l'utilisateur", "Eliminar usuario"),
        "Einstellungen und Plex-Verbindung dieses Benutzers werden entfernt" to t("This user's settings and Plex connection will be removed", "Ustawienia i połączenie Plex tego użytkownika zostaną usunięte", "Le impostazioni e la connessione Plex di questo utente verranno rimosse", "Les réglages et la connexion Plex de cet utilisateur seront supprimés", "Se eliminarán los ajustes y la conexión de Plex de este usuario"),
        "Der aktive Benutzer kann nicht gelöscht werden." to t("The active user can't be deleted.", "Aktywnego użytkownika nie można usunąć.", "L'utente attivo non può essere eliminato.", "L'utilisateur actif ne peut pas être supprimé.", "El usuario activo no se puede eliminar."),
        "PIN" to t("PIN", "PIN", "PIN", "Code PIN", "PIN"),
        "Schritt 2 von 2 · optional" to t("Step 2 of 2 · optional", "Krok 2 z 2 · opcjonalnie", "Passo 2 di 2 · facoltativo", "Étape 2 sur 2 · facultatif", "Paso 2 de 2 · opcional"),
        "4 Ziffern" to t("4 digits", "4 cyfry", "4 cifre", "4 chiffres", "4 dígitos"),
        "Überspringen" to t("Skip", "Pomiń", "Salta", "Passer", "Omitir"),
        "Schritt 1 von 2" to t("Step 1 of 2", "Krok 1 z 2", "Passo 1 di 2", "Étape 1 sur 2", "Paso 1 de 2"),
        "Neuer Benutzer" to t("New user", "Nowy użytkownik", "Nuovo utente", "Nouvel utilisateur", "Nuevo usuario"),
        "Foto" to t("Photo", "Zdjęcie", "Foto", "Photo", "Foto"),
        "Anfangsbuchstaben" to t("Initials", "Inicjały", "Iniziali", "Initiales", "Iniciales"),
        "Vorname" to t("First name", "Imię", "Nome", "Prénom", "Nombre"),
        "Nachname (optional)" to t("Last name (optional)", "Nazwisko (opcjonalnie)", "Cognome (facoltativo)", "Nom (facultatif)", "Apellido (opcional)"),
        "Farbe" to t("Color", "Kolor", "Colore", "Couleur", "Color"),
        "Foto wählen" to t("Choose photo", "Wybierz zdjęcie", "Scegli foto", "Choisir une photo", "Elegir foto"),
        "TV-Speicher oder USB-Stick" to t("TV storage or USB stick", "Pamięć TV lub pendrive USB", "Memoria del TV o chiavetta USB", "Mémoire du téléviseur ou clé USB", "Memoria del televisor o memoria USB"),
        "Speichern" to t("Save", "Zapisz", "Salva", "Enregistrer", "Guardar"),
        "Weiter" to t("Next", "Dalej", "Avanti", "Suivant", "Siguiente"),
        "Bitte einen Vornamen eingeben" to t("Please enter a first name", "Wpisz imię", "Inserisci un nome", "Veuillez saisir un prénom", "Introduce un nombre"),
        "Speicher auswählen" to t("Choose storage", "Wybierz pamięć", "Scegli memoria", "Choisir le stockage", "Elegir almacenamiento"),
        "Falsche PIN" to t("Wrong PIN", "Błędny PIN", "PIN errato", "Code PIN incorrect", "PIN incorrecto"),
        "PIN zur Bestätigung wiederholen" to t("Repeat PIN to confirm", "Powtórz PIN, aby potwierdzić", "Ripeti il PIN per confermare", "Répétez le code PIN pour confirmer", "Repite el PIN para confirmar"),
        "PINs stimmen nicht überein – bitte neu eingeben" to t("PINs don't match – please enter again", "PIN-y się nie zgadzają – wpisz ponownie", "I PIN non corrispondono – reinseriscili", "Les codes PIN ne correspondent pas – veuillez les ressaisir", "Los PIN no coinciden – vuelve a introducirlos"),
        "Abmelden" to t("Sign out", "Wyloguj", "Esci", "Se déconnecter", "Cerrar sesión"),
        "Wer schaut gerade?" to t("Who's watching?", "Kto teraz ogląda?", "Chi sta guardando?", "Qui regarde ?", "¿Quién está viendo?"),
        "Hinzufügen" to t("Add", "Dodaj", "Aggiungi", "Ajouter", "Añadir"),
        "Code wird geholt …" to t("Getting code …", "Pobieranie kodu …", "Recupero del codice …", "Récupération du code …", "Obteniendo código …"),
        "plex.tv nicht erreichbar – bitte später erneut versuchen" to t("plex.tv can't be reached – please try again later", "plex.tv jest niedostępny – spróbuj ponownie później", "plex.tv non raggiungibile – riprova più tardi", "plex.tv injoignable – veuillez réessayer plus tard", "No se puede acceder a plex.tv – inténtalo más tarde"),
        "Wartet auf Anmeldung …" to t("Waiting for sign-in …", "Oczekiwanie na zalogowanie …", "In attesa dell'accesso …", "En attente de connexion …", "Esperando el inicio de sesión …"),
        "Der Code ist abgelaufen." to t("The code has expired.", "Kod wygasł.", "Il codice è scaduto.", "Le code a expiré.", "El código ha caducado."),
        "Mit Plex anmelden" to t("Sign in with Plex", "Zaloguj przez Plex", "Accedi con Plex", "Se connecter avec Plex", "Iniciar sesión con Plex"),
        "1. Öffne am Handy oder Computer" to t("1. On your phone or computer, open", "1. Na telefonie lub komputerze otwórz", "1. Sul telefono o computer apri", "1. Sur votre téléphone ou ordinateur, ouvrez", "1. En el móvil o el ordenador, abre"),
        "2. Melde dich mit deinem Plex-Konto an und gib diesen Code ein:" to t("2. Sign in with your Plex account and enter this code:", "2. Zaloguj się na konto Plex i wpisz ten kod:", "2. Accedi con il tuo account Plex e inserisci questo codice:", "2. Connectez-vous avec votre compte Plex et saisissez ce code :", "2. Inicia sesión con tu cuenta de Plex e introduce este código:"),
        "Neuer Code" to t("New code", "Nowy kod", "Nuovo codice", "Nouveau code", "Nuevo código"),
        "Willkommen bei Amoenus" to t("Welcome to Amoenus", "Witaj w Amoenus", "Benvenuto in Amoenus", "Bienvenue dans Amoenus", "Bienvenido a Amoenus"),
        "Wer nutzt diesen Fernseher?" to t("Who uses this TV?", "Kto korzysta z tego telewizora?", "Chi usa questo televisore?", "Qui utilise ce téléviseur ?", "¿Quién usa este televisor?"),
        "Mehrere Benutzer, jeder mit eigenem Hintergrund und Favoriten" to t("Several users, each with their own background and favorites", "Kilku użytkowników, każdy z własnym tłem i ulubionymi", "Più utenti, ognuno con sfondo e preferiti propri", "Plusieurs utilisateurs, chacun avec son fond et ses favoris", "Varios usuarios, cada uno con su fondo y favoritos"),
        "Als Hauptnutzer" to t("As main user", "Jako główny użytkownik", "Come utente principale", "En tant qu'utilisateur principal", "Como usuario principal"),
        "Ein Profil für alle, Benutzer später unter Einstellungen" to t("One profile for everyone, users later in Settings", "Jeden profil dla wszystkich, użytkownicy później w Ustawieniach", "Un profilo per tutti, utenti più tardi nelle Impostazioni", "Un profil pour tous, utilisateurs plus tard dans les Réglages", "Un perfil para todos, usuarios más tarde en Ajustes"),
        "Das kannst du jederzeit unter Einstellungen › Benutzer ändern." to t("You can change this any time under Settings › Users.", "Możesz to zmienić w każdej chwili w Ustawienia › Użytkownicy.", "Puoi cambiarlo in qualsiasi momento in Impostazioni › Utenti.", "Vous pouvez modifier cela à tout moment dans Réglages › Utilisateurs.", "Puedes cambiarlo en cualquier momento en Ajustes › Usuarios."),
    )
}

/** Kurzform für die Oberfläche. */
fun tr(de: String) = I18n.tr(de)
