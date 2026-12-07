# Verbale sopralluogo – app Android

App Android (Android 8.0 e successivi, pensata per Android 13) che riproduce il modulo
"Verbale di sopralluogo – verifica temperatura ambiente" (v03).

## Cosa fa
- Tutti i campi del modulo sono compilabili: Verbale n., Data (calendario), Padiglione, Piano,
  Reparto/Servizio, Locale, Manutentore, Ditta (precompilata "EDISON NEXT"), Strumento (tipo e matricola),
  Temperatura aria interna, Valore di riferimento, Punto di misura, Esito (conforme / non conforme),
  nomi dei firmatari, osservazioni facoltative.
- Toccando un riquadro "Firma" si apre una schermata intera (orizzontale) dove si firma con il dito.
  "Cancella" per rifare, "Conferma firma" per salvarla. Tenere premuto il riquadro per eliminarla.
- "Genera PDF e invia su WhatsApp": crea il PDF A4 con la stessa impaginazione del modulo Word,
  firme comprese, e lo apre direttamente in WhatsApp (o WhatsApp Business) per scegliere il contatto.
  Se WhatsApp non c'è, si apre il menu di condivisione di Android.
- "Anteprima PDF" apre il PDF per controllarlo; "Condividi…" lo invia con qualsiasi altra app (email, Drive…).
- Il modulo resta salvato se si chiude l'app. Menu "Nuovo verbale": svuota il modulo, incrementa il numero,
  mantiene strumento, manutentore e ditta.

## Come ottenere l'APK
Opzione A – GitHub (nessun programma da installare):
1. Caricare questa cartella in un repository GitHub privato.
2. Il workflow `.github/workflows/build-apk.yml` compila l'app in automatico.
3. In "Actions" > ultima esecuzione > "Artifacts" scaricare `VerbaleSopralluogo-apk` (contiene `app-release.apk`).

Opzione B – Android Studio:
1. Aprire la cartella con Android Studio (File > Open).
2. Menu Build > Build App Bundle(s) / APK(s) > Build APK(s).
3. Il file si trova in `app/build/outputs/apk/`.

## Installazione sul telefono (Android 13)
1. Copiare il file .apk sul telefono (es. inviandolo a sé stessi su WhatsApp/Telegram o via cavo).
2. Toccare il file .apk dall'app File o dalla chat.
3. Android chiede di consentire l'installazione da quella app: "Impostazioni" > attivare
   "Consenti da questa origine" (Origini sconosciute), poi tornare indietro e toccare "Installa".
4. Se compare Play Protect ("App non riconosciuta") scegliere "Altri dettagli" > "Installa comunque".
   L'app è firmata con un certificato di sviluppo, non viene dal Play Store.
