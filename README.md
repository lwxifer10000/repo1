# SpotPatru 1.1

Aplicație Android liberă pentru cotații și evaluarea unei greutăți de metal pur. Introdu o greutate în grame pentru a vedea valoarea fiecărui metal (preț/uncie troy × grame / 31,1034768). Nu reprezintă o ofertă de cumpărare. Verifică API-ul la 30 s doar în prim-plan, până la 120 de solicitări/oră. Ora cotației aparține furnizorului.

## Compilare
Cu JDK 17 și Android SDK 35: `bash gradlew :app:assembleDebug`. Rezultatul este `app/build/outputs/apk/debug/app-debug.apk`. Nu este necesară o cheie pentru build. Pentru cotații introdu cheia proprie MetalpriceAPI în aplicație.

## Licență
Codul aplicației și pictograma: GPL-3.0-only (vezi LICENSE). Gradle Wrapper este distribuit conform Apache-2.0. Datele și serviciul extern MetalpriceAPI nu sunt acoperite de licența aplicației.
