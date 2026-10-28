# ZombieRool Classic

Base neuve de mod Minecraft 1.20.1 / Forge 47.4.10, Java 17.
Aucun code ni gameplay repris du projet ZombieRool existant.

Legacy4J 1.8.6 LTS et Factory API 2.2.9 sont requis et declares dans `mods.toml`.
Leurs fichiers ne sont pas embarques dans le JAR du mod.

L'environnement de developpement inclut Effortless Building 3.11, Flywheel et Ponder.
Embeddium 0.3.31 et Oculus 1.8.0 sont actives pour les essais de compatibilite.
Compilation et demarrage du client verifies le 28 octobre 2026 avec tous ces mods.
Aucun shader pack ni test de monde effectue.
Pour un lancement sans ces deux mods : `./gradlew runClient -Pclassic_render_mods=false`.

- Compiler : `./gradlew build`
- Tester le client : `./gradlew runClient`
- JAR : `build/libs/zombierool-classic-0.1.0.jar`

Sous Windows, utiliser `gradlew.bat`. Configurer JAVA_HOME avec un JDK 17.
Les dossiers texture, textures, sound et sounds sont exclus de Git a tous les niveaux.

## IntelliJ IDEA

Ouvrir ce dossier comme projet Gradle, avec le wrapper et Java 17 comme JVM Gradle.
Les configurations partagees `Classic - Client`, `Classic - Serveur` et
`Classic - Compiler` sont disponibles dans le menu Run.
`./gradlew genIntellijRuns` regenere aussi les lancements natifs Forge pour le debogage.
